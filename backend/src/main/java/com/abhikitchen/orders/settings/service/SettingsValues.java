package com.abhikitchen.orders.settings.service;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalTime;

/** Everything the admin configures (PRD 16.1). Times are Indian Standard Time. */
public record SettingsValues(
        @NotNull LocalTime openingTime,
        @NotNull LocalTime closingTime,
        boolean temporarilyClosed,
        @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal kitchenLatitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal kitchenLongitude,
        @NotNull @DecimalMin("0.1") @DecimalMax("100") BigDecimal serviceRadiusKm,
        @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal minOrderValue,
        @Min(1) @Max(600) int avgPrepTimeMin,
        @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal deliveryCharge,
        @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal freeDeliveryThreshold,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal taxRate,
        @Size(max = 20) String supportPhone,
        @Email @Size(max = 254) String supportEmail) {
}
