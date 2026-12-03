package com.abhikitchen.orders.service;

import com.abhikitchen.orders.domain.OrderStatus;
import com.abhikitchen.orders.domain.PaymentMethod;
import com.abhikitchen.payments.service.PaymentViews;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderViews {

    private OrderViews() {
    }

    public record QuoteRequest(UUID addressId, @Size(max = 40) String couponCode) {
    }

    /** No amounts are accepted from the client: the server prices the cart it holds (PRD 14). */
    public record PlaceRequest(@NotNull UUID addressId, @NotNull PaymentMethod paymentMethod,
            @Size(max = 40) String couponCode, @Size(max = 500) String instructions) {
    }

    public record Quote(String subtotal, String discount, String tax, String deliveryFee, String total,
            String couponCode, boolean kitchenOpen, List<PaymentMethod> paymentMethods, Integer avgPrepTimeMin) {
    }

    public record Extra(String name, String price) {
    }

    public record Item(UUID foodItemId, String name, int quantity, String unitPrice, String lineTotal,
            List<Extra> addons) {
    }

    /** The delivery address as it was when the order was placed. */
    public record Address(String label, String houseNo, String street, String landmark, String address, String city,
            String state, String pincode, BigDecimal latitude, BigDecimal longitude) {
    }

    public record Step(OrderStatus status, String reason, Instant at) {
    }

    public record Summary(UUID id, String orderNumber, OrderStatus status, String total, List<String> items,
            Instant placedAt) {
    }

    public record Detail(UUID id, String orderNumber, OrderStatus status, PaymentMethod paymentMethod,
            String subtotal, String discount, String tax, String deliveryFee, String total, String instructions,
            String reason, Instant placedAt, List<Item> items, Address address, List<Step> history,
            PaymentViews.Payment payment, boolean canCancel) {
    }

    public record Contact(UUID id, String name, String phone) {
    }

    /** For admin and kitchen. Kitchen staff get no customer, address, payment or amounts. */
    /** The latest delivery assignment of an order, as the admin sees it. */
    public record Delivery(UUID assignmentId, UUID partnerId, String partnerName, String partnerPhone,
            String status, String earning, String reason, Instant assignedAt, Instant deliveredAt) {
    }

    public record Staff(UUID id, String orderNumber, OrderStatus status, String instructions, String reason,
            Instant placedAt, List<Item> items, Contact customer, Address address, PaymentMethod paymentMethod,
            String total, List<Step> history, PaymentViews.Payment payment,
            Delivery delivery) {
    }
}
