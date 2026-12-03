package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Kitchen settings, addresses, menu and cart. All values are test samples. */
class CatalogueAndCartTest extends PostgresTest {

    record Reply(int status, String body) {
        <T> T read(String path) {
            return JsonPath.read(body, path);
        }

        String code() {
            return read("$.code");
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    private String admin;
    private String customer;

    @BeforeEach
    void signInAndConfigureKitchen() throws Exception {
        admin = call(null, post("/api/v1/auth/login"),
                "{\"email\":\"admin@example.test\",\"password\":\"test-only-password\"}").read("$.accessToken");
        assertThat(call(admin, put("/api/v1/admin/settings"), settings("5.0")).status()).isEqualTo(200);
        customer = newCustomer();
    }

    // ----- settings -----

    @Test
    void publicSettingsNeedNoSignIn() throws Exception {
        Reply reply = call(null, get("/api/v1/settings/public"), null);
        assertThat(reply.<Boolean>read("$.configured")).isTrue();
        assertThat(reply.<String>read("$.minOrderValue")).isEqualTo("150.00");
        assertThat(reply.body()).doesNotContain("kitchenLatitude", "taxRate");
    }

    @Test
    void temporaryClosureShowsAsClosed() throws Exception {
        call(admin, put("/api/v1/admin/settings"),
                settings("5.0").replace("\"temporarilyClosed\":false", "\"temporarilyClosed\":true"));
        assertThat(call(null, get("/api/v1/settings/public"), null).<Boolean>read("$.open")).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM kitchen_settings", Integer.class)).isEqualTo(1);
    }

    @Test
    void onlyAdminChangesSettings() throws Exception {
        assertThat(call(customer, put("/api/v1/admin/settings"), settings("9.0")).status()).isEqualTo(403);
    }

    // ----- addresses -----

    @Test
    void addressOutsideTheRadiusIsRefused() throws Exception {
        assertThat(call(customer, post("/api/v1/customers/addresses"), address("13.100000", false)).code())
                .isEqualTo("OUTSIDE_SERVICE_AREA");
        assertThat(call(customer, post("/api/v1/customers/addresses/check"),
                "{\"latitude\":13.1,\"longitude\":77.6412}").<Boolean>read("$.deliverable")).isFalse();
    }

    @Test
    void exactlyOneAddressStaysDefault() throws Exception {
        Reply first = call(customer, post("/api/v1/customers/addresses"), address("12.971600", false));
        assertThat(first.<Boolean>read("$.isDefault")).isTrue();
        String second = call(customer, post("/api/v1/customers/addresses"), address("12.972000", true)).read("$.id");
        Reply list = call(customer, get("/api/v1/customers/addresses"), null);
        assertThat(list.<List<String>>read("$[?(@.isDefault == true)].id")).containsExactly(second);

        call(customer, put("/api/v1/customers/addresses/" + first.<String>read("$.id") + "/default"), null);
        call(customer, delete("/api/v1/customers/addresses/" + first.<String>read("$.id")), null);
        assertThat(call(customer, get("/api/v1/customers/addresses"), null)
                .<List<String>>read("$[?(@.isDefault == true)].id")).containsExactly(second);
    }

    @Test
    void customersCannotTouchEachOthersAddresses() throws Exception {
        String id = call(customer, post("/api/v1/customers/addresses"), address("12.971600", false)).read("$.id");
        String other = newCustomer();
        assertThat(call(other, delete("/api/v1/customers/addresses/" + id), null).status()).isEqualTo(404);
        assertThat(call(other, put("/api/v1/customers/addresses/" + id), address("12.971600", true)).status())
                .isEqualTo(404);
    }

    // ----- menu -----

    @Test
    void menuIsPublicSearchableAndHidesInactiveCategories() throws Exception {
        String category = category(true);
        String marker = "Zq" + ThreadLocalRandom.current().nextInt(100000);
        String item = item(category, marker + " 100% rice", "250.00", List.of());

        assertThat(call(null, get("/api/v1/food-items/search").param("q", marker.toLowerCase()), null)
                .<Integer>read("$.total")).isEqualTo(1);
        assertThat(call(null, get("/api/v1/food-items/search").param("q", marker + " 100_"), null)
                .<Integer>read("$.total")).isZero();
        assertThat(call(null, get("/api/v1/food-items").param("category", category).param("veg", "false"), null)
                .<Integer>read("$.total")).isZero();
        assertThat(call(null, get("/api/v1/food-items/" + item), null).<String>read("$.item.price"))
                .isEqualTo("250.00");

        call(admin, put("/api/v1/admin/categories/" + category), "{\"name\":\"Hidden\",\"active\":false}");
        assertThat(call(null, get("/api/v1/food-items/" + item), null).status()).isEqualTo(404);
        assertThat(call(null, get("/api/v1/food-items").param("category", category), null)
                .<Integer>read("$.total")).isZero();
    }

    @Test
    void categoryWithDishesCannotBeDeleted() throws Exception {
        String category = category(true);
        String item = item(category, "Dish", "100.00", List.of());
        assertThat(call(admin, delete("/api/v1/admin/categories/" + category), null).code())
                .isEqualTo("CATEGORY_NOT_EMPTY");
        call(admin, delete("/api/v1/admin/food-items/" + item), null);
        assertThat(call(admin, delete("/api/v1/admin/categories/" + category), null).status()).isEqualTo(204);
    }

    @Test
    void customersCannotEditTheMenu() throws Exception {
        assertThat(call(customer, post("/api/v1/admin/categories"), "{\"name\":\"X\",\"active\":true}").status())
                .isEqualTo(403);
        assertThat(call(null, post("/api/v1/admin/categories"), "{\"name\":\"X\",\"active\":true}").status())
                .isEqualTo(401);
    }

    @Test
    void uploadedPicturesAreServedAndCanBeUsedOnTheMenu() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
        Reply uploaded = upload(admin, png);
        assertThat(uploaded.status()).as(uploaded.body()).isEqualTo(201);
        String url = uploaded.read("$.url");
        var served = mvc.perform(get(url.substring(url.indexOf("/uploads/")))).andReturn().getResponse();
        assertThat(served.getStatus()).isEqualTo(200);
        assertThat(served.getContentAsByteArray()).isEqualTo(png);
        assertThat(call(admin, post("/api/v1/admin/categories"),
                "{\"name\":\"Pictured\",\"active\":true,\"imageUrl\":\"" + url + "\"}").status()).isEqualTo(201);
    }

    @Test
    void onlyAdminsUploadAndOnlyRealPictures() throws Exception {
        assertThat(upload(admin, "<script>alert(1)</script>".getBytes()).code()).isEqualTo("UNSUPPORTED_IMAGE");
        assertThat(upload(customer, new byte[] {1}).status()).isEqualTo(403);
        assertThat(mvc.perform(get("/uploads/menu/../../pom.xml")).andReturn().getResponse().getStatus())
                .isNotEqualTo(200);
    }

    private Reply upload(String token, byte[] content) throws Exception {
        var response = mvc.perform(multipart("/api/v1/admin/uploads/images")
                        .file(new MockMultipartFile("file", "x.png", "image/png", content))
                        .header("Authorization", "Bearer " + token))
                .andReturn().getResponse();
        return new Reply(response.getStatus(), response.getContentAsString());
    }

    // ----- cart -----

    @Test
    void serverPricesTheCartAndIgnoresClientPrices() throws Exception {
        String group = group(0, 2);
        String extra = addon(group, "35.50");
        String item = item(category(true), "Biryani", "249.00", List.of(extra));

        String body = "{\"foodItemId\":\"" + item + "\",\"quantity\":2,\"addonIds\":[\"" + extra
                + "\"],\"price\":1,\"unitPrice\":\"1.00\"}";
        call(customer, post("/api/v1/cart/items"), body);
        Reply cart = call(customer, post("/api/v1/cart/items"), body);
        assertThat(cart.<Integer>read("$.items.length()")).isEqualTo(1);
        assertThat(cart.<Integer>read("$.items[0].quantity")).isEqualTo(4);
        assertThat(cart.<String>read("$.items[0].unitPrice")).isEqualTo("284.50");
        assertThat(cart.<String>read("$.subtotal")).isEqualTo("1138.00");

        call(admin, put("/api/v1/admin/food-items/" + item),
                itemJson(category(true), "Biryani", "300.00", List.of(extra)));
        assertThat(call(customer, get("/api/v1/cart"), null).<String>read("$.subtotal")).isEqualTo("1342.00");
    }

    @Test
    void addonRulesAreEnforced() throws Exception {
        String group = group(1, 1);
        String mild = addon(group, "0");
        String hot = addon(group, "0");
        String item = item(category(true), "Curry", "180.00", List.of(mild, hot));

        assertThat(add(item, 1, List.of()).code()).isEqualTo("ADDON_CHOICE_INVALID");
        assertThat(add(item, 1, List.of(mild, hot)).code()).isEqualTo("ADDON_CHOICE_INVALID");
        assertThat(add(item, 1, List.of(UUID.randomUUID().toString())).code()).isEqualTo("ADDON_UNAVAILABLE");
        assertThat(add(item, 1, List.of(mild)).status()).isEqualTo(200);
        assertThat(add(item, 1, List.of(hot)).<Integer>read("$.items.length()")).isEqualTo(2);
    }

    @Test
    void unavailableDishCannotBeAddedAndIsLeftOutOfTheSubtotal() throws Exception {
        String item = item(category(true), "Dosa", "90.00", List.of());
        add(item, 1, List.of());
        call(admin, patch("/api/v1/admin/food-items/" + item + "/availability"), "{\"available\":false}");

        Reply cart = call(customer, get("/api/v1/cart"), null);
        assertThat(cart.<Boolean>read("$.hasProblems")).isTrue();
        assertThat(cart.<String>read("$.subtotal")).isEqualTo("0.00");
        assertThat(add(item, 1, List.of()).code()).isEqualTo("ITEM_UNAVAILABLE");
    }

    @Test
    void cartLinesCanBeChangedRemovedAndArePrivate() throws Exception {
        String item = item(category(true), "Idli", "60.00", List.of());
        String line = add(item, 1, List.of()).read("$.items[0].id");
        assertThat(call(newCustomer(), delete("/api/v1/cart/items/" + line), null).status()).isEqualTo(404);
        assertThat(call(customer, put("/api/v1/cart/items/" + line), "{\"quantity\":3,\"addonIds\":[]}")
                .<String>read("$.subtotal")).isEqualTo("180.00");
        assertThat(call(customer, put("/api/v1/cart/items/" + line), "{\"quantity\":0,\"addonIds\":[]}").status())
                .isEqualTo(400);
        assertThat(call(customer, delete("/api/v1/cart/items/" + line), null)
                .<Integer>read("$.items.length()")).isZero();
        add(item, 1, List.of());
        assertThat(call(customer, delete("/api/v1/cart"), null).status()).isEqualTo(204);
        assertThat(call(customer, get("/api/v1/cart"), null).<Integer>read("$.itemCount")).isZero();
    }

    @Test
    void addonsOnACartLineCanBeChangedWhileKeepingSome() throws Exception {
        String group = group(0, 3);
        String raita = addon(group, "25");
        String egg = addon(group, "20");
        String item = item(category(true), "Biryani", "300.00", List.of(raita, egg));
        String line = add(item, 1, List.of(raita)).read("$.items[0].id");

        Reply more = call(customer, put("/api/v1/cart/items/" + line),
                "{\"quantity\":2,\"addonIds\":[\"" + raita + "\",\"" + egg + "\"]}");
        assertThat(more.status()).as(more.body()).isEqualTo(200);
        assertThat(more.<String>read("$.subtotal")).isEqualTo("690.00");
        Reply fewer = call(customer, put("/api/v1/cart/items/" + line),
                "{\"quantity\":2,\"addonIds\":[\"" + egg + "\"]}");
        assertThat(fewer.status()).as(fewer.body()).isEqualTo(200);
        assertThat(fewer.<String>read("$.subtotal")).isEqualTo("640.00");
    }

    @Test
    void simultaneousAddsDoNotLoseOrDuplicateItems() throws Exception {
        String item = item(category(true), "Vada", "40.00", List.of());
        var pool = Executors.newFixedThreadPool(6);
        try {
            List<Callable<Integer>> adds = IntStream.range(0, 6)
                    .<Callable<Integer>>mapToObj(i -> () -> add(item, 1, List.of()).status()).toList();
            for (var result : pool.invokeAll(adds)) {
                assertThat(result.get()).isEqualTo(200);
            }
        } finally {
            pool.shutdown();
        }
        Reply cart = call(customer, get("/api/v1/cart"), null);
        assertThat(cart.<Integer>read("$.items.length()")).isEqualTo(1);
        assertThat(cart.<Integer>read("$.itemCount")).isEqualTo(6);
    }

    @Test
    void deletingAnAccountRemovesItsCartAndAddresses() throws Exception {
        add(item(category(true), "Tea", "20.00", List.of()), 1, List.of());
        call(customer, post("/api/v1/customers/addresses"), address("12.971600", false));
        String id = call(customer, get("/api/v1/auth/me"), null).read("$.id");
        assertThat(call(customer, delete("/api/v1/customers/profile"), null).status()).isEqualTo(204);
        assertThat(jdbc.queryForObject("SELECT (SELECT count(*) FROM carts WHERE customer_id = ?::uuid) "
                + "+ (SELECT count(*) FROM user_addresses WHERE user_id = ?::uuid)", Integer.class, id, id)).isZero();
    }

    // ----- helpers -----

    private static String settings(String radius) {
        return """
                {"openingTime":"11:00","closingTime":"23:00","temporarilyClosed":false,
                 "kitchenLatitude":12.9716,"kitchenLongitude":77.6412,"serviceRadiusKm":%s,
                 "minOrderValue":150,"avgPrepTimeMin":25,"deliveryCharge":30,"freeDeliveryThreshold":500,
                 "taxRate":5,"supportPhone":"9000000009","supportEmail":"help@example.test"}
                """.formatted(radius).replace("\n", "");
    }

    private static String address(String latitude, boolean makeDefault) {
        return "{\"houseNo\":\"4\",\"street\":\"Test Road\",\"city\":\"Bengaluru\",\"state\":\"Karnataka\","
                + "\"pincode\":\"560038\",\"latitude\":" + latitude + ",\"longitude\":77.6412,\"makeDefault\":"
                + makeDefault + "}";
    }

    private String newCustomer() {
        // Created directly: signing up through OTP is covered by SignInTest.
        try {
            String email = "cart" + ThreadLocalRandom.current().nextLong(1_000_000_000L) + "@example.test";
            call(null, post("/api/v1/auth/send-otp"), "{\"channel\":\"EMAIL\",\"destination\":\"" + email + "\"}");
            String registration = call(null, post("/api/v1/auth/verify-otp"), "{\"channel\":\"EMAIL\",\"destination\":\""
                    + email + "\",\"code\":\"" + RecordingOtpSenders.SENT.get(email) + "\"}").read("$.registrationToken");
            return call(null, post("/api/v1/auth/register"), "{\"registrationToken\":\"" + registration
                    + "\",\"name\":\"Cart Tester\",\"phone\":\"9123456780\"}").read("$.accessToken");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String category(boolean active) throws Exception {
        return call(admin, post("/api/v1/admin/categories"), "{\"name\":\"Cat\",\"active\":" + active + "}")
                .read("$.id");
    }

    private String group(int min, int max) throws Exception {
        return call(admin, post("/api/v1/admin/addon-groups"),
                "{\"name\":\"Group\",\"minSelect\":" + min + ",\"maxSelect\":" + max + "}").read("$.id");
    }

    private String addon(String group, String price) throws Exception {
        return call(admin, post("/api/v1/admin/addons"), "{\"groupId\":\"" + group + "\",\"name\":\"Addon"
                + ThreadLocalRandom.current().nextInt(100000) + "\",\"price\":" + price + ",\"active\":true}")
                .read("$.id");
    }

    private static String itemJson(String category, String name, String price, List<String> addons) {
        String ids = addons.isEmpty() ? "" : "\"" + String.join("\",\"", addons) + "\"";
        return "{\"categoryId\":\"" + category + "\",\"name\":\"" + name + "\",\"price\":" + price
                + ",\"veg\":true,\"available\":true,\"preparationTimeMin\":20,\"featured\":false,\"addonIds\":["
                + ids + "]}";
    }

    private String item(String category, String name, String price, List<String> addons) throws Exception {
        Reply reply = call(admin, post("/api/v1/admin/food-items"), itemJson(category, name, price, addons));
        assertThat(reply.status()).as(reply.body()).isEqualTo(201);
        return reply.read("$.item.id");
    }

    private Reply add(String item, int quantity, List<String> addons) throws Exception {
        String ids = addons.isEmpty() ? "" : "\"" + String.join("\",\"", addons) + "\"";
        return call(customer, post("/api/v1/cart/items"),
                "{\"foodItemId\":\"" + item + "\",\"quantity\":" + quantity + ",\"addonIds\":[" + ids + "]}");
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
