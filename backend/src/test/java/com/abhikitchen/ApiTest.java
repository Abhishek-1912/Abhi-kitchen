package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** An open kitchen with one dish and one customer, and short ways to call the API. */
abstract class ApiTest extends PostgresTest {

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

    protected String admin;
    protected String dish;
    protected Shopper customer;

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

    // ----- helpers -----

    protected static <T> T result(Future<T> future) {
        try {
            return future.get();
        } catch (InterruptedException | ExecutionException e) {
            throw new IllegalStateException(e);
        }
    }

    protected void configureKitchen(boolean closed) throws Exception {
        // Hours are set around the present, so these tests pass at any time of day.
        LocalTime now = LocalTime.now(ZoneId.of("Asia/Kolkata"));
        DateTimeFormatter time = DateTimeFormatter.ofPattern("HH:mm");
        ok(admin, put("/api/v1/admin/settings"), "{\"openingTime\":\"" + time.format(now.minusHours(2))
                + "\",\"closingTime\":\"" + time.format(now.plusHours(2)) + "\",\"temporarilyClosed\":" + closed
                + ",\"kitchenLatitude\":12.9716,\"kitchenLongitude\":77.6412,\"serviceRadiusKm\":5,"
                + "\"minOrderValue\":150,\"avgPrepTimeMin\":25,\"deliveryCharge\":30,\"freeDeliveryThreshold\":500,"
                + "\"taxRate\":5}");
    }

    protected String signIn(String email) throws Exception {
        return ok(null, post("/api/v1/auth/login"),
                "{\"email\":\"" + email + "\",\"password\":\"test-only-password\"}").read("$.accessToken");
    }

    protected Shopper newShopper() throws Exception {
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

    protected String coupon(Integer maxUsage, Integer perCustomer) throws Exception {
        String code = "T" + ThreadLocalRandom.current().nextLong(1_000_000_000L);
        Instant now = Instant.now();
        ok(admin, post("/api/v1/admin/coupons"), "{\"code\":\"" + code + "\",\"discountType\":\"PERCENTAGE\","
                + "\"discountValue\":10,\"startDate\":\"" + now.minus(1, ChronoUnit.DAYS) + "\",\"expiryDate\":\""
                + now.plus(1, ChronoUnit.DAYS) + "\",\"maxUsage\":" + maxUsage + ",\"perCustomerLimit\":"
                + perCustomer + ",\"active\":true}");
        return code;
    }

    protected void fill(Shopper shopper, int quantity) throws Exception {
        ok(shopper.token(), post("/api/v1/cart/items"),
                "{\"foodItemId\":\"" + dish + "\",\"quantity\":" + quantity + ",\"addonIds\":[]}");
    }

    protected static String body(Shopper shopper, String method, String coupon) {
        return "{\"addressId\":\"" + shopper.addressId() + "\",\"paymentMethod\":\"" + method + "\""
                + (coupon == null ? "" : ",\"couponCode\":\"" + coupon + "\"") + "}";
    }

    protected static String key() {
        return UUID.randomUUID().toString();
    }

    protected Reply place(Shopper shopper, String key, String json) throws Exception {
        MockHttpServletRequestBuilder request = post("/api/v1/orders");
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        return call(shopper.token(), request, json);
    }

    protected String order(Shopper shopper) throws Exception {
        fill(shopper, 1);
        Reply reply = place(shopper, key(), body(shopper, "COD", null));
        assertThat(reply.status()).as(reply.body()).isEqualTo(201);
        return reply.read("$.id");
    }

    protected Reply status(String token, String order, String status, String reason) throws Exception {
        return call(token, put("/api/v1/admin/orders/" + order + "/status"), "{\"status\":\"" + status + "\""
                + (reason == null ? "" : ",\"reason\":\"" + reason + "\"") + "}");
    }

    protected Reply ok(String token, MockHttpServletRequestBuilder request, String json) throws Exception {
        Reply reply = call(token, request, json);
        assertThat(reply.status()).as(reply.body()).isBetween(200, 299);
        return reply;
    }

    protected Reply call(String token, MockHttpServletRequestBuilder request, String json) throws Exception {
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
