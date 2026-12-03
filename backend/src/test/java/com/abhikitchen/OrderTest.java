package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Orders paid in cash, coupons, order statuses and the switched-off online payment addresses. */
class OrderTest extends PostgresTest {

    record Reply(int status, String body) {
        <T> T read(String path) {
            return JsonPath.read(body, path);
        }

        String code() {
            return read("$.code");
        }
    }

    record Shopper(String token, String addressId) {
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    private String admin;
    private String dish;
    private Shopper customer;

    @BeforeEach
    void openKitchenWithOneDish() throws Exception {
        admin = signIn("admin@example.test");
        configureKitchen(false);
        String category = ok(admin, post("/api/v1/admin/categories"), "{\"name\":\"Mains\",\"active\":true}")
                .read("$.id");
        dish = ok(admin, post("/api/v1/admin/food-items"), "{\"categoryId\":\"" + category
                + "\",\"name\":\"Thali\",\"price\":200,\"veg\":true,\"available\":true,\"preparationTimeMin\":20,"
                + "\"featured\":false,\"addonIds\":[]}").read("$.item.id");
        customer = newShopper();
    }

    @Test
    void cashOrderIsPricedByTheServerAndEmptiesTheCart() throws Exception {
        String code = coupon(null, null);
        fill(customer, 2);
        Reply quote = ok(customer.token(), post("/api/v1/orders/quote"), "{\"couponCode\":\"" + code + "\"}");
        assertThat(quote.<String>read("$.total")).isEqualTo("408.00");
        assertThat(quote.<List<String>>read("$.paymentMethods")).containsExactly("COD");

        Reply order = place(customer, key(), "{\"addressId\":\"" + customer.addressId()
                + "\",\"paymentMethod\":\"COD\",\"couponCode\":\"" + code.toLowerCase()
                + "\",\"total\":1,\"subtotal\":1}");
        assertThat(order.status()).as(order.body()).isEqualTo(201);
        assertThat(order.<String>read("$.status")).isEqualTo("PLACED");
        assertThat(order.<String>read("$.orderNumber")).startsWith("AK-");
        assertThat(order.<String>read("$.subtotal")).isEqualTo("400.00");
        assertThat(order.<String>read("$.discount")).isEqualTo("40.00");
        assertThat(order.<String>read("$.tax")).isEqualTo("18.00");
        assertThat(order.<String>read("$.deliveryFee")).isEqualTo("30.00");
        assertThat(order.<String>read("$.total")).isEqualTo("408.00");
        assertThat(order.<String>read("$.payment.codStatus")).isEqualTo("PENDING");
        assertThat(order.<String>read("$.payment.amount")).isEqualTo("408.00");
        assertThat(order.<String>read("$.address.city")).isEqualTo("Bengaluru");
        assertThat(ok(customer.token(), get("/api/v1/cart"), null).<Integer>read("$.itemCount")).isZero();
    }

    @Test
    void laterMenuAndAddressChangesDoNotRewriteAnOrder() throws Exception {
        String id = order(customer);
        ok(admin, patch("/api/v1/admin/food-items/" + dish + "/availability"), "{\"available\":false}");
        call(customer.token(), delete("/api/v1/customers/addresses/" + customer.addressId()), null);
        Reply order = ok(customer.token(), get("/api/v1/orders/" + id), null);
        assertThat(order.<String>read("$.items[0].unitPrice")).isEqualTo("200.00");
        assertThat(order.<String>read("$.address.street")).isEqualTo("Test Road");
    }

    @Test
    void repeatingARequestMakesOnlyOneOrder() throws Exception {
        fill(customer, 1);
        String key = key();
        var pool = Executors.newFixedThreadPool(4);
        try {
            Callable<String> send = () -> place(customer, key, body(customer, "COD", null)).read("$.id");
            var ids = pool.invokeAll(List.of(send, send, send, send)).stream().map(OrderTest::result).distinct();
            assertThat(ids).hasSize(1);
        } finally {
            pool.shutdown();
        }
        assertThat(ok(customer.token(), get("/api/v1/orders"), null).<Integer>read("$.total")).isEqualTo(1);
    }

    @Test
    void ordersThatCannotBeFulfilledAreRefused() throws Exception {
        assertThat(place(customer, key(), body(customer, "COD", null)).code()).isEqualTo("CART_EMPTY");
        fill(customer, 1);
        assertThat(place(customer, null, body(customer, "COD", null)).code()).isEqualTo("IDEMPOTENCY_KEY_REQUIRED");
        // Someone else's address does not exist for this customer.
        assertThat(place(customer, key(), body(newShopper(), "COD", null)).status()).isEqualTo(404);
        configureKitchen(true);
        assertThat(place(customer, key(), body(customer, "COD", null)).code()).isEqualTo("KITCHEN_CLOSED");
        configureKitchen(false);
        ok(admin, put("/api/v1/admin/food-items/" + dish),
                "{\"categoryId\":\"" + ok(null, get("/api/v1/food-items/" + dish), null).<String>read("$.item.categoryId")
                        + "\",\"name\":\"Thali\",\"price\":100,\"veg\":true,\"available\":true,"
                        + "\"preparationTimeMin\":20,\"featured\":false,\"addonIds\":[]}");
        assertThat(place(customer, key(), body(customer, "COD", null)).code()).isEqualTo("BELOW_MINIMUM_ORDER");
        assertThat(ok(customer.token(), get("/api/v1/orders"), null).<Integer>read("$.total")).isZero();
    }

    @Test
    void onlinePaymentIsSwitchedOff() throws Exception {
        fill(customer, 1);
        for (String method : List.of("UPI", "CARD")) {
            Reply reply = place(customer, key(), body(customer, method, null));
            assertThat(reply.status()).isEqualTo(503);
            assertThat(reply.code()).isEqualTo("ONLINE_PAYMENT_UNAVAILABLE");
        }
        assertThat(ok(customer.token(), get("/api/v1/orders"), null).<Integer>read("$.total")).isZero();
        assertThat(ok(customer.token(), get("/api/v1/cart"), null).<Integer>read("$.itemCount")).isEqualTo(1);

        String some = "{\"orderId\":\"" + UUID.randomUUID()
                + "\",\"providerOrderId\":\"x\",\"paymentId\":\"x\",\"signature\":\"x\"}";
        assertThat(call(customer.token(), post("/api/v1/payments/create-order"), some).status()).isEqualTo(503);
        assertThat(call(customer.token(), post("/api/v1/payments/verify"), some).status()).isEqualTo(503);
        assertThat(call(null, post("/api/v1/payments/webhooks/razorpay"), "{}").status()).isEqualTo(503);
        assertThat(call(null, post("/api/v1/payments/create-order"), some).status()).isEqualTo(401);
    }

    @Test
    void cashPaymentsArePrivateAndCannotBeRefundedOrReconciledEarly() throws Exception {
        fill(customer, 1);
        String payment = place(customer, key(), body(customer, "COD", null)).read("$.payment.id");
        assertThat(call(customer.token(), get("/api/v1/payments/" + payment), null).status()).isEqualTo(200);
        assertThat(call(admin, get("/api/v1/payments/" + payment), null).status()).isEqualTo(200);
        assertThat(call(newShopper().token(), get("/api/v1/payments/" + payment), null).status()).isEqualTo(404);
        assertThat(call(customer.token(), post("/api/v1/payments/" + payment + "/refund"), null).status())
                .isEqualTo(403);
        assertThat(call(admin, post("/api/v1/payments/" + payment + "/refund"), null).code())
                .isEqualTo("REFUND_NOT_APPLICABLE");
        assertThat(call(admin, patch("/api/v1/admin/payments/" + payment + "/cod"), "{\"reconciled\":true}").code())
                .isEqualTo("CASH_NOT_COLLECTED");
        assertThat(call(admin, get("/api/v1/admin/payments"), null).status()).isEqualTo(200);
        assertThat(call(admin, get("/api/v1/admin/refunds"), null).status()).isEqualTo(200);
    }

    @Test
    void couponLimitsHoldAndACancelledOrderGivesTheUseBack() throws Exception {
        String code = coupon(null, 1);
        fill(customer, 1);
        String first = place(customer, key(), body(customer, "COD", code)).read("$.id");
        fill(customer, 1);
        assertThat(place(customer, key(), body(customer, "COD", code)).code()).isEqualTo("COUPON_USED_UP");
        ok(customer.token(), post("/api/v1/orders/" + first + "/cancel"), null);
        assertThat(place(customer, key(), body(customer, "COD", code)).status()).isEqualTo(201);
    }

    @Test
    void theLastUseOfACouponGoesToOnlyOneOfTwoCustomers() throws Exception {
        String code = coupon(1, null);
        Shopper other = newShopper();
        fill(customer, 1);
        fill(other, 1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            List<Callable<Integer>> both = List.of(
                    () -> place(customer, key(), body(customer, "COD", code)).status(),
                    () -> place(other, key(), body(other, "COD", code)).status());
            var statuses = pool.invokeAll(both).stream().map(OrderTest::result).toList();
            assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void theKitchenMovesAnOrderForwardOneStepAtATime() throws Exception {
        String id = order(customer);
        assertThat(status(admin, id, "PREPARING", null).code()).isEqualTo("INVALID_STATUS_CHANGE");
        assertThat(status(admin, id, "DELIVERED", null).code()).isEqualTo("STATUS_NOT_SETTABLE");
        assertThat(status(customer.token(), id, "ACCEPTED", null).status()).isEqualTo(403);
        assertThat(status(admin, id, "ACCEPTED", null).status()).isEqualTo(200);
        assertThat(call(customer.token(), post("/api/v1/orders/" + id + "/cancel"), null).code())
                .isEqualTo("TOO_LATE_TO_CANCEL");
        status(admin, id, "PREPARING", null);
        status(admin, id, "READY_FOR_PICKUP", null);
        Reply order = ok(customer.token(), get("/api/v1/orders/" + id), null);
        assertThat(order.<List<String>>read("$.history[*].status"))
                .containsExactly("PLACED", "ACCEPTED", "PREPARING", "READY_FOR_PICKUP");
        assertThat(ok(admin, get("/api/v1/admin/orders?status=READY_FOR_PICKUP&size=100"), null)
                .<List<String>>read("$.items[*].id")).contains(id);
    }

    @Test
    void rejectingNeedsAReasonAndDropsTheCashDue() throws Exception {
        String id = order(customer);
        assertThat(status(admin, id, "REJECTED", " ").code()).isEqualTo("REASON_REQUIRED");
        assertThat(status(admin, id, "REJECTED", "Out of rice").status()).isEqualTo(200);
        Reply order = ok(customer.token(), get("/api/v1/orders/" + id), null);
        assertThat(order.<String>read("$.reason")).isEqualTo("Out of rice");
        assertThat(order.<String>read("$.payment.status")).isEqualTo("FAILED");
        assertThat(ok(customer.token(), get("/api/v1/orders?group=cancelled"), null).<Integer>read("$.total"))
                .isEqualTo(1);
        assertThat(call(customer.token(), get("/api/v1/orders/" + id + "/delivery-otp"), null).code())
                .isEqualTo("OTP_NOT_AVAILABLE");
    }

    @Test
    void onlyTheOwningCustomerSeesTheOrderAndItsDeliveryCode() throws Exception {
        String id = order(customer);
        String otp = ok(customer.token(), get("/api/v1/orders/" + id + "/delivery-otp"), null).read("$.otp");
        assertThat(otp).matches("\\d{4}");
        assertThat(jdbc.queryForObject("SELECT delivery_otp_encrypted FROM orders WHERE id = ?::uuid",
                String.class, id)).hasSizeGreaterThan(20);

        String stranger = newShopper().token();
        assertThat(call(stranger, get("/api/v1/orders/" + id), null).status()).isEqualTo(404);
        assertThat(call(stranger, get("/api/v1/orders/" + id + "/delivery-otp"), null).status()).isEqualTo(404);
        assertThat(call(stranger, post("/api/v1/orders/" + id + "/cancel"), null).status()).isEqualTo(404);
        assertThat(call(admin, get("/api/v1/orders/" + id + "/delivery-otp"), null).status()).isEqualTo(403);
        assertThat(ok(admin, get("/api/v1/admin/orders/" + id), null).body()).doesNotContainIgnoringCase("otp");
    }

    @Test
    void kitchenStaffSeeTheFoodButNotTheCustomerOrTheMoney() throws Exception {
        String id = order(customer);
        String email = "cook" + ThreadLocalRandom.current().nextLong(1_000_000_000L) + "@example.test";
        jdbc.update("INSERT INTO users (name, phone, email, password_hash, role) SELECT 'Cook', ?, ?, "
                + "password_hash, 'KITCHEN_STAFF' FROM users WHERE role = 'ADMIN' LIMIT 1",
                "+918" + ThreadLocalRandom.current().nextLong(100_000_000L, 999_999_999L), email);
        String cook = signIn(email);

        Reply seen = ok(cook, get("/api/v1/admin/orders/" + id), null);
        assertThat(seen.<String>read("$.items[0].name")).isEqualTo("Thali");
        assertThat(seen.<Object>read("$.customer")).isNull();
        assertThat(seen.<Object>read("$.address")).isNull();
        assertThat(seen.<Object>read("$.total")).isNull();
        assertThat(seen.<Object>read("$.payment")).isNull();
        assertThat(ok(cook, get("/api/v1/admin/kitchen/orders"), null).<List<String>>read("$[*].id")).contains(id);
        assertThat(status(cook, id, "ACCEPTED", null).status()).isEqualTo(403);
        status(admin, id, "ACCEPTED", null);
        assertThat(status(cook, id, "PREPARING", null).status()).isEqualTo(200);
        assertThat(call(cook, post("/api/v1/admin/orders/" + id + "/cancel"), "{\"reason\":\"x\"}").status())
                .isEqualTo(403);
    }

    @Test
    void anAccountWithAnOrderInProgressCannotBeDeleted() throws Exception {
        String id = order(customer);
        assertThat(call(customer.token(), delete("/api/v1/customers/profile"), null).code())
                .isEqualTo("ORDER_IN_PROGRESS");
        assertThat(ok(customer.token(), get("/api/v1/customers/addresses"), null).<Integer>read("$.length()"))
                .isEqualTo(1);
        ok(customer.token(), post("/api/v1/orders/" + id + "/cancel"), null);
        assertThat(call(customer.token(), delete("/api/v1/customers/profile"), null).status()).isEqualTo(204);
    }

    @Test
    void reorderingRefillsTheCartAndSaysWhatIsGone() throws Exception {
        String id = order(customer);
        assertThat(ok(customer.token(), post("/api/v1/orders/" + id + "/reorder"), null)
                .<Integer>read("$.cart.itemCount")).isEqualTo(1);
        ok(admin, patch("/api/v1/admin/food-items/" + dish + "/availability"), "{\"available\":false}");
        assertThat(ok(customer.token(), post("/api/v1/orders/" + id + "/reorder"), null)
                .<List<String>>read("$.skipped")).hasSize(1);
    }

    // ----- helpers -----

    private static <T> T result(Future<T> future) {
        try {
            return future.get();
        } catch (InterruptedException | ExecutionException e) {
            throw new IllegalStateException(e);
        }
    }

    private void configureKitchen(boolean closed) throws Exception {
        // Hours are set around the present, so these tests pass at any time of day.
        LocalTime now = LocalTime.now(ZoneId.of("Asia/Kolkata"));
        DateTimeFormatter time = DateTimeFormatter.ofPattern("HH:mm");
        ok(admin, put("/api/v1/admin/settings"), "{\"openingTime\":\"" + time.format(now.minusHours(2))
                + "\",\"closingTime\":\"" + time.format(now.plusHours(2)) + "\",\"temporarilyClosed\":" + closed
                + ",\"kitchenLatitude\":12.9716,\"kitchenLongitude\":77.6412,\"serviceRadiusKm\":5,"
                + "\"minOrderValue\":150,\"avgPrepTimeMin\":25,\"deliveryCharge\":30,\"freeDeliveryThreshold\":500,"
                + "\"taxRate\":5}");
    }

    private String signIn(String email) throws Exception {
        return ok(null, post("/api/v1/auth/login"),
                "{\"email\":\"" + email + "\",\"password\":\"test-only-password\"}").read("$.accessToken");
    }

    private Shopper newShopper() throws Exception {
        String email = "order" + ThreadLocalRandom.current().nextLong(1_000_000_000L) + "@example.test";
        ok(null, post("/api/v1/auth/send-otp"), "{\"channel\":\"EMAIL\",\"destination\":\"" + email + "\"}");
        String registration = ok(null, post("/api/v1/auth/verify-otp"), "{\"channel\":\"EMAIL\",\"destination\":\""
                + email + "\",\"code\":\"" + RecordingOtpSenders.SENT.get(email) + "\"}").read("$.registrationToken");
        String token = ok(null, post("/api/v1/auth/register"), "{\"registrationToken\":\"" + registration
                + "\",\"name\":\"Order Tester\",\"phone\":\"9123456781\"}").read("$.accessToken");
        String address = ok(token, post("/api/v1/customers/addresses"), "{\"houseNo\":\"4\",\"street\":\"Test Road\","
                + "\"city\":\"Bengaluru\",\"state\":\"Karnataka\",\"pincode\":\"560038\",\"latitude\":12.9716,"
                + "\"longitude\":77.6412}").read("$.id");
        return new Shopper(token, address);
    }

    private String coupon(Integer maxUsage, Integer perCustomer) throws Exception {
        String code = "T" + ThreadLocalRandom.current().nextLong(1_000_000_000L);
        Instant now = Instant.now();
        ok(admin, post("/api/v1/admin/coupons"), "{\"code\":\"" + code + "\",\"discountType\":\"PERCENTAGE\","
                + "\"discountValue\":10,\"startDate\":\"" + now.minus(1, ChronoUnit.DAYS) + "\",\"expiryDate\":\""
                + now.plus(1, ChronoUnit.DAYS) + "\",\"maxUsage\":" + maxUsage + ",\"perCustomerLimit\":"
                + perCustomer + ",\"active\":true}");
        return code;
    }

    private void fill(Shopper shopper, int quantity) throws Exception {
        ok(shopper.token(), post("/api/v1/cart/items"),
                "{\"foodItemId\":\"" + dish + "\",\"quantity\":" + quantity + ",\"addonIds\":[]}");
    }

    private static String body(Shopper shopper, String method, String coupon) {
        return "{\"addressId\":\"" + shopper.addressId() + "\",\"paymentMethod\":\"" + method + "\""
                + (coupon == null ? "" : ",\"couponCode\":\"" + coupon + "\"") + "}";
    }

    private static String key() {
        return UUID.randomUUID().toString();
    }

    private Reply place(Shopper shopper, String key, String json) throws Exception {
        MockHttpServletRequestBuilder request = post("/api/v1/orders");
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        return call(shopper.token(), request, json);
    }

    private String order(Shopper shopper) throws Exception {
        fill(shopper, 1);
        Reply reply = place(shopper, key(), body(shopper, "COD", null));
        assertThat(reply.status()).as(reply.body()).isEqualTo(201);
        return reply.read("$.id");
    }

    private Reply status(String token, String order, String status, String reason) throws Exception {
        return call(token, put("/api/v1/admin/orders/" + order + "/status"), "{\"status\":\"" + status + "\""
                + (reason == null ? "" : ",\"reason\":\"" + reason + "\"") + "}");
    }

    private Reply ok(String token, MockHttpServletRequestBuilder request, String json) throws Exception {
        Reply reply = call(token, request, json);
        assertThat(reply.status()).as(reply.body()).isBetween(200, 299);
        return reply;
    }

    private Reply call(String token, MockHttpServletRequestBuilder request, String json) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        var response = mvc.perform(request).andReturn().getResponse();
        return new Reply(response.getStatus(), response.getContentAsString());
    }
}
