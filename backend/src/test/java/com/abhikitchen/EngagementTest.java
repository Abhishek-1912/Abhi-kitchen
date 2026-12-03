package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.abhikitchen.notifications.service.NotificationService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Notifications, reviews, home screen banners and popular dishes. */
class EngagementTest extends DeliveryApiTest {

    @Autowired
    NotificationService notifications;

    private List<String> types(String token, String order) throws Exception {
        return ok(token, get("/api/v1/notifications?size=100"), null)
                .read("$.items[?(@.orderId=='" + order + "')].type");
    }

    @Test
    void theCustomerIsToldAboutEachStepOnce() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        String first = assign(order, rider).read("$.id");
        ok(rider.token(), post("/api/v1/delivery/assignments/" + first + "/reject"), "{\"reason\":\"Flat tyre\"}");
        String job = outForDelivery(order, rider);
        assertThat(complete(rider, job, deliveryCode(order)).status()).isEqualTo(200);

        assertThat(types(customer.token(), order)).containsExactlyInAnyOrder("ORDER_PLACED", "ORDER_ACCEPTED",
                "ORDER_PREPARING", "ORDER_READY_FOR_PICKUP", "ORDER_DELIVERY_ASSIGNED", "ORDER_DELIVERY_ASSIGNED",
                "ORDER_PICKED_UP", "ORDER_OUT_FOR_DELIVERY", "ORDER_DELIVERED");
        assertThat(types(rider.token(), order)).containsExactly("DELIVERY_OFFERED", "DELIVERY_OFFERED");
    }

    @Test
    void notificationsBelongToTheirReader() throws Exception {
        String order = order(customer);
        String id = ok(customer.token(), get("/api/v1/notifications"), null).read("$.items[0].id");
        Shopper other = newShopper();

        assertThat(call(other.token(), put("/api/v1/notifications/" + id + "/read"), null).status()).isEqualTo(404);
        assertThat(types(other.token(), order)).isEmpty();
        assertThat(ok(customer.token(), put("/api/v1/notifications/" + id + "/read"), null).<Boolean>read("$.read"))
                .isTrue();
        assertThat(call(null, get("/api/v1/notifications"), null).status()).isEqualTo(401);
    }

    @Test
    void aDeviceFollowsWhoeverSignedInLast() throws Exception {
        Shopper other = newShopper();
        String device = "device-" + UUID.randomUUID();
        String json = "{\"token\":\"" + device + "\",\"platform\":\"ANDROID\"}";
        ok(customer.token(), post("/api/v1/notifications/tokens"), json);
        ok(other.token(), post("/api/v1/notifications/tokens"), json);

        // The first account can no longer remove it.
        ok(customer.token(), delete("/api/v1/notifications/tokens/" + device), null);
        assertThat(devices(device)).isEqualTo(1);
        ok(other.token(), delete("/api/v1/notifications/tokens/" + device), null);
        assertThat(devices(device)).isZero();
    }

    private int devices(String token) {
        return jdbc.queryForObject("SELECT count(*) FROM notification_tokens WHERE device_token = ?", Integer.class,
                token);
    }

    @Test
    void offersNeedAYesFromTheCustomer() throws Exception {
        assertThat(ok(customer.token(), get("/api/v1/notifications/consent"), null).<Boolean>read("$.promotional"))
                .isFalse();
        ok(customer.token(), put("/api/v1/notifications/consent"), "{\"promotional\":true}");
        assertThat(ok(customer.token(), get("/api/v1/notifications/consent"), null).<Boolean>read("$.promotional"))
                .isTrue();
        assertThat(call(admin, put("/api/v1/notifications/consent"), "{\"promotional\":true}").status())
                .isEqualTo(403);
    }

    @Test
    void anOrderLeftWaitingAlertsThoseWhoCanAcceptItOnce() throws Exception {
        String allowed = staff(true);
        String notAllowed = staff(false);
        String waiting = order(customer);
        String fresh = order(newShopper());
        jdbc.update("UPDATE orders SET created_at = now() - interval '11 minutes' WHERE id = ?::uuid", waiting);

        notifications.alertUnaccepted();
        notifications.alertUnaccepted();

        assertThat(types(admin, waiting)).containsExactly("ORDER_UNACCEPTED");
        assertThat(types(allowed, waiting)).containsExactly("ORDER_UNACCEPTED");
        assertThat(types(notAllowed, waiting)).isEmpty();
        assertThat(types(admin, fresh)).isEmpty();
        assertThat(orderStatus(waiting)).isEqualTo("PLACED");
    }

    private String staff(boolean canAccept) throws Exception {
        String email = "cook" + UUID.randomUUID() + "@example.test";
        ok(admin, post("/api/v1/admin/staff"), "{\"name\":\"Cook\",\"phone\":\"" + phone() + "\",\"email\":\""
                + email + "\",\"password\":\"test-only-password\",\"canAcceptRejectOrders\":" + canAccept + "}");
        return signIn(email);
    }

    @Test
    void onlyTheCustomerReviewsADeliveredOrderAndOnlyOnce() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        String review = "{\"rating\":4,\"comment\":\"Tasty\"}";
        assertThat(call(customer.token(), post("/api/v1/orders/" + order + "/review"), review).code())
                .isEqualTo("ORDER_NOT_DELIVERED");
        String job = outForDelivery(order, rider);
        complete(rider, job, deliveryCode(order));

        assertThat(call(newShopper().token(), post("/api/v1/orders/" + order + "/review"), review).status())
                .isEqualTo(404);
        assertThat(call(customer.token(), post("/api/v1/orders/" + order + "/review"), "{\"rating\":6}").status())
                .isEqualTo(400);
        assertThat(call(customer.token(), post("/api/v1/orders/" + order + "/review"), review).status())
                .isEqualTo(201);
        assertThat(call(customer.token(), post("/api/v1/orders/" + order + "/review"), review).code())
                .isEqualTo("ALREADY_REVIEWED");
        assertThat(ok(customer.token(), get("/api/v1/reviews/me"), null).<String>read("$.items[0].comment"))
                .isEqualTo("Tasty");

        // Only delivered food counts towards popularity.
        assertThat(ok(null, get("/api/v1/food-items?popular=true&size=100"), null)
                .<List<String>>read("$.items[*].id")).contains(dish);
    }

    @Test
    void aDishNobodyHasReceivedIsNotPopular() throws Exception {
        order(customer);
        assertThat(ok(null, get("/api/v1/food-items?popular=true&size=100"), null)
                .<List<String>>read("$.items[*].id")).doesNotContain(dish);
    }

    @Test
    void theHomeScreenShowsActiveBannersInOrder() throws Exception {
        String title = "B" + UUID.randomUUID();
        String second = banner(title + "-second", true, 902);
        banner(title + "-first", true, 901);
        banner(title + "-hidden", false, 900);

        List<String> shown = ok(null, get("/api/v1/banners"), null).read("$[*].title");
        assertThat(shown.stream().filter(t -> t.startsWith(title)))
                .containsExactly(title + "-first", title + "-second");

        ok(admin, delete("/api/v1/admin/banners/" + second), null);
        assertThat(ok(null, get("/api/v1/banners"), null).<List<String>>read("$[*].title"))
                .doesNotContain(title + "-second");
        assertThat(call(customer.token(), post("/api/v1/admin/banners"), "{}").status()).isEqualTo(403);
        assertThat(call(admin, post("/api/v1/admin/banners"),
                "{\"title\":\"x\",\"imageUrl\":\"javascript:alert(1)\"}").status()).isEqualTo(400);
    }

    private String banner(String title, boolean active, int order) throws Exception {
        return ok(admin, post("/api/v1/admin/banners"), "{\"title\":\"" + title
                + "\",\"imageUrl\":\"https://img.example.test/a.jpg\",\"active\":" + active + ",\"sortOrder\":"
                + order + "}").read("$.id");
    }
}
