package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.abhikitchen.tracking.service.TrackingService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Partners, assignments, the trip, the delivery code, cash at the door and location. */
class DeliveryTest extends DeliveryApiTest {

    @Autowired
    TrackingService trackingService;

    @Test
    void aCashDeliveryRunsFromAssignmentToReconciliation() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        String job = assign(order, rider).read("$.id");
        assertThat(orderStatus(order)).isEqualTo("DELIVERY_ASSIGNED");

        Reply offered = ok(rider.token(), get("/api/v1/delivery/assignments/" + job), null);
        assertThat(offered.<Object>read("$.customer")).isNull();
        assertThat(offered.<Object>read("$.address")).isNull();
        assertThat(offered.<String>read("$.area")).contains("Bengaluru");
        assertThat(offered.<String>read("$.cashToCollect")).isEqualTo("240.00");

        Reply accepted = step(rider, job, "accept");
        assertThat(accepted.<String>read("$.customer.name")).isEqualTo("Order Tester");
        assertThat(accepted.<String>read("$.address.street")).isEqualTo("Test Road");
        assertThat(accepted.body()).doesNotContainIgnoringCase("otp");
        step(rider, job, "pickup");
        assertThat(orderStatus(order)).isEqualTo("PICKED_UP");
        step(rider, job, "start-trip");
        assertThat(orderStatus(order)).isEqualTo("OUT_FOR_DELIVERY");

        String code = deliveryCode(order);
        assertThat(complete(rider, job, code).code()).isEqualTo("CASH_NOT_COLLECTED");
        step(rider, job, "cod-collected");
        step(rider, job, "cod-collected");
        assertThat(complete(rider, job, wrong(code)).code()).isEqualTo("WRONG_DELIVERY_CODE");
        Reply done = complete(rider, job, code);
        assertThat(done.status()).as(done.body()).isEqualTo(200);
        assertThat(done.<Object>read("$.customer")).isNull();
        assertThat(orderStatus(order)).isEqualTo("DELIVERED");

        Reply seen = ok(admin, get("/api/v1/admin/orders/" + order), null);
        assertThat(seen.<String>read("$.payment.codStatus")).isEqualTo("COLLECTED");
        String payment = seen.read("$.payment.id");
        assertThat(ok(admin, patch("/api/v1/admin/payments/" + payment + "/cod"), "{\"reconciled\":true}")
                .<String>read("$.codStatus")).isEqualTo("RECONCILED");

        Reply history = ok(rider.token(), get("/api/v1/delivery/history"), null);
        assertThat(history.<String>read("$.items[0].earning")).isEqualTo("40.00");
        assertThat(history.<String>read("$.items[0].status")).isEqualTo("DELIVERED");
        assertThat(ok(admin, get("/api/v1/admin/partners/" + rider.id() + "/deliveries"), null)
                .<Integer>read("$.total")).isEqualTo(1);
    }

    @Test
    void onlyApprovedOnlinePartnersGetReadyOrders() throws Exception {
        Rider pending = newRider();
        assertThat(online(pending, true).code()).isEqualTo("PARTNER_NOT_APPROVED");
        approve(pending);
        String order = readyOrder(customer);
        assertThat(assign(order, pending).code()).isEqualTo("PARTNER_UNAVAILABLE");
        online(pending, true);
        assertThat(assign(order(customer), pending).code()).isEqualTo("ORDER_NOT_READY");
        assertThat(assign(order, pending).status()).isEqualTo(201);
        assertThat(assign(order, readyRider()).code()).isEqualTo("ORDER_NOT_READY");
        assertThat(call(customer.token(), post("/api/v1/admin/orders/" + order + "/assign-delivery"),
                "{\"partnerId\":\"" + pending.id() + "\"}").status()).isEqualTo(403);
    }

    @Test
    void aDeclinedOrCancelledDeliveryGoesBackToTheKitchen() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        String first = assign(order, rider).read("$.id");
        assertThat(call(rider.token(), post("/api/v1/delivery/assignments/" + first + "/reject"),
                "{\"reason\":\"Flat tyre\"}").status()).isEqualTo(204);
        assertThat(orderStatus(order)).isEqualTo("READY_FOR_PICKUP");

        String second = assign(order, rider).read("$.id");
        step(rider, second, "accept");
        assertThat(ok(admin, post("/api/v1/admin/orders/" + order + "/cancel-delivery"),
                "{\"reason\":\"Reassigning\"}").<String>read("$.status")).isEqualTo("CANCELLED");
        assertThat(orderStatus(order)).isEqualTo("READY_FOR_PICKUP");
        assertThat(call(rider.token(), post("/api/v1/delivery/assignments/" + second + "/pickup"), null).code())
                .isEqualTo("WRONG_DELIVERY_STEP");

        String third = assign(order, rider).read("$.id");
        step(rider, third, "accept");
        step(rider, third, "pickup");
        assertThat(call(admin, post("/api/v1/admin/orders/" + order + "/cancel-delivery"),
                "{\"reason\":\"x\"}").code()).isEqualTo("ALREADY_PICKED_UP");
    }

    @Test
    void aPartnerHasOnlyOneDeliveryUnderWay() throws Exception {
        Rider rider = readyRider();
        String one = assign(readyOrder(customer), rider).read("$.id");
        String two = assign(readyOrder(customer), rider).read("$.id");
        step(rider, one, "accept");
        assertThat(call(rider.token(), post("/api/v1/delivery/assignments/" + two + "/accept"), null).code())
                .isEqualTo("PARTNER_BUSY");
        assertThat(online(rider, false).code()).isEqualTo("DELIVERY_IN_PROGRESS");
        assertThat(call(admin, patch("/api/v1/admin/partners/" + rider.id() + "/status"), "{\"active\":false}")
                .code()).isEqualTo("PARTNER_HAS_DELIVERY");
    }

    @Test
    void partnersCannotTouchEachOthersDeliveries() throws Exception {
        Rider rider = readyRider();
        Rider other = readyRider();
        String order = readyOrder(customer);
        String job = assign(order, rider).read("$.id");
        assertThat(call(other.token(), get("/api/v1/delivery/assignments/" + job), null).status()).isEqualTo(404);
        assertThat(call(other.token(), post("/api/v1/delivery/assignments/" + job + "/accept"), null).status())
                .isEqualTo(404);
        step(rider, job, "accept");
        assertThat(call(other.token(), get("/api/v1/orders/" + order + "/tracking"), null).status()).isEqualTo(404);
        assertThat(call(rider.token(), get("/api/v1/orders/" + order + "/delivery-otp"), null).status())
                .isEqualTo(403);
    }

    @Test
    void guessingTheDeliveryCodeLocksIt() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        String job = outForDelivery(order, rider);
        String code = deliveryCode(order);
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(complete(rider, job, wrong(code)).code()).isEqualTo("WRONG_DELIVERY_CODE");
        }
        assertThat(complete(rider, job, code).code()).isEqualTo("TOO_MANY_CODE_ATTEMPTS");
        jdbc.update("UPDATE delivery_assignments SET otp_locked_until = now() - interval '1 second' "
                + "WHERE id = ?::uuid", job);
        assertThat(complete(rider, job, code).status()).isEqualTo(200);
    }

    @Test
    void locationIsSharedOnlyWhileADeliveryIsUnderWayAndThenRemoved() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        assertThat(location(rider, "12.9700", null).code()).isEqualTo("NO_ACTIVE_DELIVERY");
        String job = assign(order, rider).read("$.id");
        assertThat(location(rider, "12.9700", null).code()).isEqualTo("NO_ACTIVE_DELIVERY");
        step(rider, job, "accept");
        assertThat(location(rider, "12.9702", null).status()).isEqualTo(204);
        // A point queued while offline arrives late: kept, but it does not move the map back.
        assertThat(location(rider, "12.9701", Instant.now().minusSeconds(30)).status()).isEqualTo(204);
        assertThat(location(rider, "12.9703", Instant.now().plusSeconds(600)).code())
                .isEqualTo("LOCATION_TIME_INVALID");

        Reply tracked = ok(customer.token(), get("/api/v1/orders/" + order + "/tracking"), null);
        assertThat(tracked.<Double>read("$.location.latitude")).isEqualTo(12.9702);
        assertThat(tracked.<String>read("$.rider.name")).isEqualTo("Rider");
        assertThat(call(newShopper().token(), get("/api/v1/orders/" + order + "/tracking"), null).status())
                .isEqualTo(404);
        assertThat(call(null, get("/api/v1/orders/" + order + "/tracking"), null).status()).isEqualTo(401);
        assertThat(ok(rider.token(), get("/api/v1/orders/" + order + "/tracking"), null)
                .<String>read("$.orderStatus")).isEqualTo("DELIVERY_ASSIGNED");

        step(rider, job, "pickup");
        step(rider, job, "start-trip");
        step(rider, job, "cod-collected");
        complete(rider, job, deliveryCode(order));
        Reply after = ok(customer.token(), get("/api/v1/orders/" + order + "/tracking"), null);
        assertThat(after.<Object>read("$.location")).isNull();
        assertThat(after.<Object>read("$.rider")).isNull();
        assertThat(call(rider.token(), get("/api/v1/orders/" + order + "/tracking"), null).status()).isEqualTo(404);
        assertThat(location(rider, "12.9704", null).code()).isEqualTo("NO_ACTIVE_DELIVERY");

        trackingService.purgeFinished();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM delivery_locations WHERE assignment_id = ?::uuid",
                Integer.class, job)).isZero();
    }

    @Test
    void aDeactivatedPartnerIsShutOut() throws Exception {
        Rider rider = readyRider();
        ok(admin, patch("/api/v1/admin/partners/" + rider.id() + "/status"), "{\"active\":false}");
        assertThat(call(rider.token(), get("/api/v1/delivery/assignments"), null).code())
                .isEqualTo("PARTNER_NOT_APPROVED");
        assertThat(ok(rider.token(), get("/api/v1/delivery/profile"), null).<String>read("$.availability"))
                .isEqualTo("OFFLINE");
    }

    @Test
    void twoPartnersCannotShareAContact() throws Exception {
        String phone = phone();
        String body = "{\"name\":\"Rider\",\"phone\":\"" + phone + "\",\"vehicleType\":\"Bike\"}";
        assertThat(call(admin, post("/api/v1/admin/partners"), body).status()).isEqualTo(201);
        assertThat(call(admin, post("/api/v1/admin/partners"), body).code()).isEqualTo("CONTACT_IN_USE");
        assertThat(ok(admin, get("/api/v1/admin/partners"), null).<List<String>>read("$.items[*].phone"))
                .contains("+91" + phone);
    }

    @Test
    void aFailedDeliveryCancelsTheOrderAndFreesThePartner() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        String job = assign(order, rider).read("$.id");
        step(rider, job, "accept");
        step(rider, job, "pickup");
        step(rider, job, "start-trip");
        assertThat(call(admin, post("/api/v1/admin/orders/" + order + "/cancel"), "{\"reason\":\"x\"}").code())
                .isEqualTo("INVALID_STATUS_CHANGE");
        assertThat(fail(admin, order, " ").status()).isEqualTo(400);
        assertThat(fail(customer.token(), order, "x").status()).isEqualTo(403);
        assertThat(fail(rider.token(), order, "x").status()).isEqualTo(403);

        assertThat(fail(admin, order, "Nobody at the door").status()).isEqualTo(204);

        Reply seen = ok(customer.token(), get("/api/v1/orders/" + order), null);
        assertThat(seen.<String>read("$.status")).isEqualTo("CANCELLED");
        assertThat(seen.<String>read("$.reason")).isEqualTo("Nobody at the door");
        assertThat(seen.<String>read("$.payment.status")).isEqualTo("FAILED");
        assertThat(ok(rider.token(), get("/api/v1/delivery/history"), null).<String>read("$.items[0].status"))
                .isEqualTo("FAILED");
        assertThat(call(rider.token(), post("/api/v1/delivery/assignments/" + job + "/cod-collected"), null).code())
                .isEqualTo("WRONG_DELIVERY_STEP");
        step(rider, assign(readyOrder(customer), rider).read("$.id"), "accept");
        assertThat(fail(admin, order, "again").code()).isEqualTo("INVALID_STATUS_CHANGE");
    }

    @Test
    void cashAlreadyTakenStaysOnRecordWhenADeliveryFails() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        outForDelivery(order, rider);
        fail(admin, order, "Food spilled");
        assertThat(ok(admin, get("/api/v1/admin/orders/" + order), null).<String>read("$.payment.codStatus"))
                .isEqualTo("COLLECTED");
    }

    @Test
    void onlyCookedUndeliveredOrdersCanFail() throws Exception {
        String waiting = readyOrder(customer);
        assertThat(fail(admin, waiting, "No partner available").status()).isEqualTo(204);
        assertThat(orderStatus(waiting)).isEqualTo("CANCELLED");

        String placed = order(customer);
        assertThat(fail(admin, placed, "x").code()).isEqualTo("INVALID_STATUS_CHANGE");

        Rider rider = readyRider();
        String delivered = readyOrder(customer);
        String job = outForDelivery(delivered, rider);
        complete(rider, job, deliveryCode(delivered));
        assertThat(fail(admin, delivered, "x").code()).isEqualTo("INVALID_STATUS_CHANGE");
        assertThat(orderStatus(delivered)).isEqualTo("DELIVERED");
    }

    private Reply fail(String token, String order, String reason) throws Exception {
        return call(token, post("/api/v1/admin/orders/" + order + "/delivery-failed"),
                "{\"reason\":\"" + reason + "\"}");
    }

    @Test
    void thirdPartyDeliveryIsSwitchedOff() throws Exception {
        String path = "/api/v1/admin/orders/" + UUID.randomUUID() + "/third-party-";
        assertThat(call(admin, post(path + "quote"), null).status()).isEqualTo(503);
        assertThat(call(admin, post(path + "delivery"), null).status()).isEqualTo(503);
        assertThat(call(null, post("/api/v1/delivery/webhooks/someone"), "{}").status()).isEqualTo(503);
        assertThat(call(customer.token(), post(path + "quote"), null).status()).isEqualTo(403);
    }
}
