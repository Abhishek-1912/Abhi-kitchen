package com.abhikitchen.tracking.service;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class TrackingViews {

    private TrackingViews() {
    }

    /** {@code recordedAt} lets points queued while offline be sent later; without it, now is assumed. */
    public record Point(@NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
            @DecimalMin("0") @DecimalMax("100000") BigDecimal accuracy,
            @DecimalMin("0") @DecimalMax("360") BigDecimal heading, Instant recordedAt) {
    }

    public record Position(BigDecimal latitude, BigDecimal longitude, BigDecimal accuracy, BigDecimal heading,
            Instant recordedAt) {
    }

    public record Place(BigDecimal latitude, BigDecimal longitude) {
    }

    public record Rider(String name, String phone, String deliveryStatus) {
    }

    /** No estimated time yet: that needs a mapping provider's route data (PRD 11.4). */
    public record Tracking(UUID orderId, String orderStatus, Rider rider, Position location, Place pickup,
            Place destination) {
    }

    /** Pushed on {@code /topic/orders/{orderId}/tracking}; type is STATUS or LOCATION. */
    public record Update(String type, UUID orderId, String orderStatus, Position location) {
    }

    /** Pushed on {@code /topic/kitchen/orders}; the board then reads the order. */
    public record KitchenUpdate(UUID orderId, String orderStatus) {
    }
}
