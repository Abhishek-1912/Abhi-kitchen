package com.abhikitchen.payments.service;

import java.time.Instant;
import java.util.UUID;

public final class PaymentViews {

    private PaymentViews() {
    }

    public record Payment(UUID id, UUID orderId, String provider, String method, String amount, String status,
            String codStatus, Instant createdAt) {
    }

    public record Customer(String name, String phone) {
    }

    public record OrderRef(String orderNumber, Customer customer) {
    }

    /** A row of the admin's payment list: a payment with the order and customer it belongs to. */
    public record AdminPayment(UUID id, UUID orderId, String orderNumber, Customer customer, String provider,
            String method, String amount, String status, String codStatus, Instant createdAt) {
    }

    public record Refund(UUID id, UUID paymentId, String amount, String status, String reason, Instant createdAt) {
    }
}
