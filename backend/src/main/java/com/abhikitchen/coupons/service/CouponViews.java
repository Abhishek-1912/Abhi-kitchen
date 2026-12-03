package com.abhikitchen.coupons.service;

import com.abhikitchen.coupons.domain.DiscountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class CouponViews {

    private CouponViews() {
    }

    public record Input(
            @NotNull @Pattern(regexp = "[A-Za-z0-9]{3,40}", message = "Use 3 to 40 letters or digits") String code,
            @NotNull DiscountType discountType,
            @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal discountValue,
            @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal minOrderAmount,
            @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal maxDiscount,
            @NotNull Instant startDate,
            @NotNull Instant expiryDate,
            @Min(1) Integer maxUsage,
            @Min(1) Integer perCustomerLimit,
            @NotNull Boolean active) {
    }

    public record Admin(UUID id, String code, DiscountType discountType, String discountValue, String minOrderAmount,
            String maxDiscount, Instant startDate, Instant expiryDate, Integer maxUsage, Integer perCustomerLimit,
            boolean active, long timesUsed) {
    }

    public record Offer(String code, DiscountType discountType, String discountValue, String minOrderAmount,
            String maxDiscount, Instant expiryDate) {
    }
}
