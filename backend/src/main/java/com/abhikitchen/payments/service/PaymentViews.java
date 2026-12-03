package com.abhikitchen.payments.service;

import java.time.Instant;
import java.util.UUID;

public final class PaymentViews {

    private PaymentViews() {
    }

    public record Payment(UUID id, UUID orderId, String provider, String method, String amount, String status,
            String codStatus, Instant createdAt) {
    }

    public record Refund(UUID id, UUID paymentId, String amount, String status, String reason, Instant createdAt) {
    }
}
