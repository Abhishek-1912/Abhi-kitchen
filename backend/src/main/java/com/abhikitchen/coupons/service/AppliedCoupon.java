package com.abhikitchen.coupons.service;

import java.math.BigDecimal;
import java.util.UUID;

public record AppliedCoupon(UUID couponId, String code, BigDecimal discount) {
}
