package com.abhikitchen.delivery.service;

import com.abhikitchen.orders.service.OrderViews;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DeliveryViews {

    private DeliveryViews() {
    }

    public record NewPartner(@NotBlank @Size(max = 120) String name, @NotBlank String phone,
            @Email @Size(max = 254) String email, @NotBlank @Size(max = 30) String vehicleType,
            @Size(max = 20) String vehicleNumber) {
    }

    public record Assign(@NotNull UUID partnerId,
            @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal earning) {
    }

    public record Partner(UUID id, String name, String phone, String email, String vehicleType,
            String vehicleNumber, String approvalStatus, boolean active, String availability, boolean onDelivery) {
    }

    public record Pickup(String name, BigDecimal latitude, BigDecimal longitude, String supportPhone) {
    }

    /**
     * A delivery as its partner sees it. The customer's name, phone, full address and food are given only
     * from acceptance until the delivery ends; before that only the area. The delivery code is never here.
     */
    public record Job(UUID id, UUID orderId, String orderNumber, String status, String earning,
            String paymentMethod, String cashToCollect, Pickup pickup, String area, OrderViews.Contact customer,
            OrderViews.Address address, List<OrderViews.Item> items, String instructions, Instant assignedAt) {
    }

    public record Past(UUID id, String orderNumber, String status, String earning, String rejectReason,
            Instant assignedAt, Instant deliveredAt) {
    }

    /** An assignment as the admin sees it. */
    public record Assignment(UUID id, UUID orderId, String orderNumber, UUID partnerId, String status,
            String earning, String rejectReason, Instant assignedAt, Instant acceptedAt, Instant pickedUpAt,
            Instant deliveredAt) {
    }

    /** The live delivery of one order, for tracking. */
    public record Live(UUID assignmentId, UUID partnerUserId, String partnerName, String partnerPhone,
            String status) {
    }
}
