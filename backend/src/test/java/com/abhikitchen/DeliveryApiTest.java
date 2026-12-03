package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

/** Short ways to get a partner and an order to a given point in a delivery. */
abstract class DeliveryApiTest extends ApiTest {

    record Rider(String id, String token) {
    }

    protected static String phone() {
        return "9" + ThreadLocalRandom.current().nextLong(100_000_000L, 999_999_999L);
    }

    protected Rider newRider() throws Exception {
        String email = "rider" + ThreadLocalRandom.current().nextLong(1_000_000_000L) + "@example.test";
        String id = ok(admin, post("/api/v1/admin/partners"), "{\"name\":\"Rider\",\"phone\":\"" + phone()
                + "\",\"email\":\"" + email + "\",\"vehicleType\":\"Bike\"}").read("$.id");
        ok(null, post("/api/v1/auth/send-otp"), "{\"channel\":\"EMAIL\",\"destination\":\"" + email + "\"}");
        String token = ok(null, post("/api/v1/auth/verify-otp"), "{\"channel\":\"EMAIL\",\"destination\":\""
                + email + "\",\"code\":\"" + RecordingOtpSenders.SENT.get(email) + "\"}").read("$.accessToken");
        return new Rider(id, token);
    }

    protected void approve(Rider rider) throws Exception {
        ok(admin, put("/api/v1/admin/partners/" + rider.id() + "/approval"), "{\"decision\":\"APPROVED\"}");
    }

    protected Reply online(Rider rider, boolean online) throws Exception {
        return call(rider.token(), put("/api/v1/delivery/availability"), "{\"online\":" + online + "}");
    }

    protected Rider readyRider() throws Exception {
        Rider rider = newRider();
        approve(rider);
        assertThat(online(rider, true).status()).isEqualTo(200);
        return rider;
    }

    protected String readyOrder(Shopper shopper) throws Exception {
        String id = order(shopper);
        for (String step : new String[] {"ACCEPTED", "PREPARING", "READY_FOR_PICKUP"}) {
            assertThat(status(admin, id, step, null).status()).isEqualTo(200);
        }
        return id;
    }

    protected Reply assign(String order, Rider rider) throws Exception {
        return call(admin, post("/api/v1/admin/orders/" + order + "/assign-delivery"),
                "{\"partnerId\":\"" + rider.id() + "\",\"earning\":40}");
    }

    protected Reply step(Rider rider, String job, String step) throws Exception {
        return ok(rider.token(), post("/api/v1/delivery/assignments/" + job + "/" + step), null);
    }

    protected String outForDelivery(String order, Rider rider) throws Exception {
        String job = assign(order, rider).read("$.id");
        step(rider, job, "accept");
        step(rider, job, "pickup");
        step(rider, job, "start-trip");
        step(rider, job, "cod-collected");
        return job;
    }

    protected Reply complete(Rider rider, String job, String code) throws Exception {
        return call(rider.token(), post("/api/v1/delivery/assignments/" + job + "/complete"),
                "{\"otp\":\"" + code + "\"}");
    }

    protected Reply location(Rider rider, String latitude, Instant at) throws Exception {
        return call(rider.token(), post("/api/v1/delivery/location"), "{\"latitude\":" + latitude
                + ",\"longitude\":77.6412" + (at == null ? "" : ",\"recordedAt\":\"" + at + "\"") + "}");
    }

    protected String deliveryCode(String order) throws Exception {
        return ok(customer.token(), get("/api/v1/orders/" + order + "/delivery-otp"), null).read("$.otp");
    }

    protected static String wrong(String code) {
        return code.equals("0000") ? "0001" : "0000";
    }

    protected String orderStatus(String order) throws Exception {
        return ok(admin, get("/api/v1/admin/orders/" + order), null).read("$.status");
    }
}
