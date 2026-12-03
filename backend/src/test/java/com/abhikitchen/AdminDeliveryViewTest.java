package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.List;
import org.junit.jupiter.api.Test;

/** What the admin dashboard needs to see about deliveries and payments (PRD 8.3). */
class AdminDeliveryViewTest extends DeliveryApiTest {

    @Test
    void anAdminOrderShowsItsLatestAssignment() throws Exception {
        Rider rider = readyRider();
        String order = readyOrder(customer);
        assertThat(adminOrder(order).<Object>read("$.delivery")).isNull();

        String job = assign(order, rider).read("$.id");
        Reply assigned = adminOrder(order);
        assertThat(assigned.<String>read("$.delivery.assignmentId")).isEqualTo(job);
        assertThat(assigned.<String>read("$.delivery.partnerId")).isEqualTo(rider.id());
        assertThat(assigned.<String>read("$.delivery.partnerName")).isEqualTo("Rider");
        assertThat(assigned.<String>read("$.delivery.partnerPhone")).isNotBlank();
        assertThat(assigned.<String>read("$.delivery.status")).isEqualTo("REQUESTED");
        assertThat(assigned.<String>read("$.delivery.earning")).isEqualTo("40.00");

        ok(rider.token(), post("/api/v1/delivery/assignments/" + job + "/reject"), "{\"reason\":\"Flat tyre\"}");
        Reply declined = adminOrder(order);
        assertThat(declined.<String>read("$.delivery.status")).isEqualTo("REJECTED");
        assertThat(declined.<String>read("$.delivery.reason")).isEqualTo("Flat tyre");

        Rider second = readyRider();
        String again = assign(order, second).read("$.id");
        assertThat(adminOrder(order).<String>read("$.delivery.assignmentId")).isEqualTo(again);

        List<String> listed = ok(admin, get("/api/v1/admin/orders?size=100"), null)
                .read("$.items[?(@.id=='" + order + "')].delivery.assignmentId");
        assertThat(listed).containsExactly(again);
    }

    @Test
    void theAdminPaymentListNamesTheOrderAndCustomer() throws Exception {
        String order = order(customer);
        String number = adminOrder(order).read("$.orderNumber");

        Reply payments = ok(admin, get("/api/v1/admin/payments?size=100"), null);
        String row = "$.items[?(@.orderId=='" + order + "')]";
        assertThat(payments.<List<String>>read(row + ".orderNumber")).containsExactly(number);
        assertThat(payments.<List<String>>read(row + ".customer.name")).containsExactly("Order Tester");
        assertThat(payments.<List<String>>read(row + ".customer.phone")).hasSize(1);
        assertThat(payments.<List<String>>read(row + ".status")).hasSize(1);

        // The customer's own view of a payment carries no extra fields.
        assertThat(ok(customer.token(), get("/api/v1/orders/" + order), null).body()).doesNotContain("\"customer\"");
    }

    private Reply adminOrder(String order) throws Exception {
        return ok(admin, get("/api/v1/admin/orders/" + order), null);
    }
}
