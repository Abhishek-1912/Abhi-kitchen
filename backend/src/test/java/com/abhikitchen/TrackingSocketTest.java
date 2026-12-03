package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.converter.ByteArrayMessageConverter;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

/** The socket over a real connection: what arrives, and who is refused. */
class TrackingSocketTest extends DeliveryApiTest {

    private static final String KITCHEN = "/topic/kitchen/orders";

    @LocalServerPort
    int port;

    private final List<WebSocketStompClient> clients = new ArrayList<>();

    /** Takes the payload as bytes whatever its content type. */
    private static final class AnyContent extends ByteArrayMessageConverter {
        @Override
        protected boolean supportsMimeType(MessageHeaders headers) {
            return true;
        }
    }

    private static final class Listener extends StompSessionHandlerAdapter implements StompFrameHandler {
        final BlockingQueue<String> received = new LinkedBlockingQueue<>();
        final BlockingQueue<String> refused = new LinkedBlockingQueue<>();
        StompSession session;

        @Override
        public Type getPayloadType(StompHeaders headers) {
            return byte[].class;
        }

        @Override
        public void handleFrame(StompHeaders headers, Object payload) {
            // The session handler gets ERROR frames; subscriptions get messages.
            if (headers.getDestination() == null) {
                refused.add("error");
            } else {
                received.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        }

        @Override
        public void handleException(StompSession session, StompCommand command, StompHeaders headers, byte[] payload,
                Throwable exception) {
            throw new AssertionError("The client could not read a message", exception);
        }

        @Override
        public void handleTransportError(StompSession session, Throwable exception) {
            refused.add("closed");
        }

        String next() throws InterruptedException {
            return received.poll(5, TimeUnit.SECONDS);
        }
    }

    @AfterEach
    void disconnect() {
        clients.forEach(WebSocketStompClient::stop);
    }

    @Test
    void theCustomerHearsStatusAndLocationOfTheirOwnOrder() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        Listener watching = listen(customer.token(), topic(order));
        Listener board = listen(admin, KITCHEN);

        String job = assign(order, rider).read("$.id");
        assertThat(watching.next()).contains("STATUS", "DELIVERY_ASSIGNED");
        assertThat(board.next()).contains(order, "DELIVERY_ASSIGNED");

        step(rider, job, "accept");
        location(rider, "12.9705", null);
        assertThat(watching.next()).contains("LOCATION", "12.9705");
    }

    @Test
    void nobodyElseMayListen() throws Exception {
        String order = readyOrder(customer);
        assertRefused(newShopper().token(), topic(order));
        assertRefused(readyRider().token(), topic(order));
        assertRefused(customer.token(), KITCHEN);
        assertRefused(customer.token(), "/topic/orders/*/tracking");
        assertRefused(customer.token(), "/topic/**");
        assertRefused("not-a-token", topic(order));
    }

    @Test
    void aPartnerTakenOffADeliveryStopsHearingIt() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        String job = assign(order, rider).read("$.id");
        step(rider, job, "accept");
        Listener former = listen(rider.token(), topic(order));
        location(rider, "12.9704", null);
        assertThat(former.next()).contains("12.9704");
        ok(admin, post("/api/v1/admin/orders/" + order + "/cancel-delivery"), "{\"reason\":\"Reassigning\"}");
        Rider next = readyRider();
        step(next, assign(order, next).read("$.id"), "accept");
        location(next, "12.9706", null);
        assertThat(former.received.poll(2, TimeUnit.SECONDS)).isNull();
    }

    @Test
    void clientsCannotPublish() throws Exception {
        String order = readyOrder(customer);
        Listener watching = listen(customer.token(), topic(order));
        Listener intruder = listen(newShopper().token(), null);
        intruder.session.send(topic(order), "{\"type\":\"STATUS\"}".getBytes(StandardCharsets.UTF_8));
        assertThat(intruder.refused.poll(5, TimeUnit.SECONDS)).isNotNull();
        assertThat(watching.received.poll(1, TimeUnit.SECONDS)).isNull();
        // The listener really is connected: a change made through the API does reach it.
        assertThat(status(admin, order, "REJECTED", "x").status()).isEqualTo(409);
        ok(admin, post("/api/v1/admin/orders/" + order + "/assign-delivery"),
                "{\"partnerId\":\"" + readyRider().id() + "\"}");
        assertThat(watching.next()).contains("DELIVERY_ASSIGNED");
    }

    private static String topic(String order) {
        return "/topic/orders/" + order + "/tracking";
    }

    private Listener connect(String token) {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new AnyContent());
        clients.add(client);
        client.start();
        Listener listener = new Listener();
        StompHeaders headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + token);
        client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), headers, listener)
                .whenComplete((session, failure) -> {
                    if (failure != null) {
                        listener.refused.add("not connected");
                    } else {
                        listener.session = session;
                    }
                });
        return listener;
    }

    private Listener listen(String token, String destination) throws Exception {
        Listener listener = connect(token);
        for (int i = 0; i < 100 && listener.session == null; i++) {
            Thread.sleep(50);
        }
        assertThat(listener.session).as("connected").isNotNull();
        if (destination != null) {
            listener.session.subscribe(destination, listener);
            // The simple broker sends no receipt, so give the subscription a moment to register.
            Thread.sleep(500);
        }
        return listener;
    }

    private void assertRefused(String token, String destination) throws Exception {
        Listener listener = connect(token);
        for (int i = 0; i < 100 && listener.session == null && listener.refused.isEmpty(); i++) {
            Thread.sleep(50);
        }
        if (listener.session != null) {
            listener.session.subscribe(destination, listener);
        }
        assertThat(listener.refused.poll(5, TimeUnit.SECONDS)).as(destination).isNotNull();
    }
}
