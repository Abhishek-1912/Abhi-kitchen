package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Dashboard, reports, and the admin's management of customers and kitchen staff. */
class AdminOverviewTest extends DeliveryApiTest {

    private Reply dashboard() throws Exception {
        return ok(admin, get("/api/v1/admin/dashboard"), null);
    }

    private static BigDecimal money(Reply reply, String path) {
        return new BigDecimal(reply.<String>read(path));
    }

    @Test
    void aDeliveredCashOrderShowsUpInTheFigures() throws Exception {
        Rider rider = readyRider();
        Reply before = dashboard();
        String order = readyOrder(customer);
        String job = outForDelivery(order, rider);
        complete(rider, job, deliveryCode(order));
        Reply after = dashboard();
        BigDecimal total = new BigDecimal(
                ok(admin, get("/api/v1/admin/orders/" + order), null).<String>read("$.total"));

        assertThat(money(after, "$.totalSales").subtract(money(before, "$.totalSales"))).isEqualByComparingTo(total);
        assertThat(money(after, "$.todaySales").subtract(money(before, "$.todaySales"))).isEqualByComparingTo(total);
        assertThat(money(after, "$.cashCollected").subtract(money(before, "$.cashCollected")))
                .isEqualByComparingTo(total);
        assertThat(after.<Integer>read("$.completedOrders") - before.<Integer>read("$.completedOrders")).isOne();

        String today = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();
        Reply sales = ok(admin, get("/api/v1/admin/reports/sales"), null);
        assertThat(sales.<List<String>>read("$.rows[*].starting")).contains(today);
        for (String group : new String[] {"week", "month"}) {
            assertThat(ok(admin, get("/api/v1/admin/reports/sales?groupBy=" + group), null).<String>read("$.sales"))
                    .isEqualTo(sales.<String>read("$.sales"));
        }
        assertThat(ok(admin, get("/api/v1/admin/reports/popular-items"), null)
                .<List<String>>read("$[*].foodItemId")).contains(dish);
        assertThat(ok(admin, get("/api/v1/admin/reports/orders"), null).<Integer>read("$.byStatus.DELIVERED"))
                .isPositive();
        assertThat(ok(admin, get("/api/v1/admin/reports/payments"), null).<List<String>>read("$.methods[*].method"))
                .contains("COD");
        assertThat(ok(admin, get("/api/v1/admin/reports/delivery"), null)
                .<List<String>>read("$[?(@.partnerId=='" + rider.id() + "')].earnings")).containsExactly("40.00");
    }

    @Test
    void reportsAreForTheAdminAndRefuseNonsense() throws Exception {
        assertThat(call(customer.token(), get("/api/v1/admin/dashboard"), null).status()).isEqualTo(403);
        assertThat(call(admin, get("/api/v1/admin/reports/sales?groupBy=year"), null).code())
                .isEqualTo("INVALID_GROUP");
        assertThat(call(admin, get("/api/v1/admin/reports/orders?from=2026-02-01&to=2026-01-01"), null).code())
                .isEqualTo("INVALID_PERIOD");
        assertThat(call(admin, get("/api/v1/admin/reports/orders?from=nonsense"), null).status()).isEqualTo(400);
        // A period with nothing in it is empty, not an error.
        Reply empty = ok(admin, get("/api/v1/admin/reports/orders?from=2001-01-01&to=2001-01-31"), null);
        assertThat(empty.<Integer>read("$.orders")).isZero();
    }

    @Test
    void theAdminFindsACustomerAndTheirOrders() throws Exception {
        String order = order(customer);
        String email = ok(customer.token(), get("/api/v1/customers/profile"), null).read("$.email");

        Reply found = ok(admin, get("/api/v1/admin/customers?q=" + email), null);
        assertThat(found.<Integer>read("$.total")).isOne();
        String id = found.read("$.items[0].id");
        assertThat(ok(admin, get("/api/v1/admin/customers/" + id), null).<String>read("$.orders.items[0].id"))
                .isEqualTo(order);
        // Wildcards are searched for literally.
        assertThat(ok(admin, get("/api/v1/admin/customers?q=%25"), null).<Integer>read("$.total")).isZero();
        assertThat(call(customer.token(), get("/api/v1/admin/customers"), null).status()).isEqualTo(403);
    }

    @Test
    void staffCanDoOnlyWhatTheyAreAllowed() throws Exception {
        String email = "cook" + UUID.randomUUID() + "@example.test";
        String json = "{\"name\":\"Cook\",\"phone\":\"" + phone() + "\",\"email\":\"" + email
                + "\",\"password\":\"test-only-password\",\"canAcceptRejectOrders\":false}";
        String id = ok(admin, post("/api/v1/admin/staff"), json).read("$.id");
        assertThat(call(admin, post("/api/v1/admin/staff"), json).code()).isEqualTo("CONTACT_IN_USE");
        String cook = signIn(email);
        String order = order(customer);

        assertThat(status(cook, order, "ACCEPTED", null).status()).isEqualTo(403);
        ok(admin, put("/api/v1/admin/staff/" + id), "{\"active\":true,\"canAcceptRejectOrders\":true}");
        assertThat(status(cook, order, "ACCEPTED", null).status()).isEqualTo(200);
        assertThat(call(cook, get("/api/v1/admin/dashboard"), null).status()).isEqualTo(403);
        assertThat(call(cook, get("/api/v1/admin/staff"), null).status()).isEqualTo(403);

        ok(admin, put("/api/v1/admin/staff/" + id), "{\"active\":false,\"canAcceptRejectOrders\":true}");
        assertThat(call(cook, get("/api/v1/admin/orders"), null).status()).isEqualTo(401);
    }

    @Test
    void aStaffPasswordMustBeLong() throws Exception {
        assertThat(call(admin, post("/api/v1/admin/staff"), "{\"name\":\"Cook\",\"phone\":\"" + phone()
                + "\",\"email\":\"short" + UUID.randomUUID() + "@example.test\",\"password\":\"short\"}").status())
                .isEqualTo(400);
    }
}
