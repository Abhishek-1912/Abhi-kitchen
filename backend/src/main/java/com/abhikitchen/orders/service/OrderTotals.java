package com.abhikitchen.orders.service;

import com.abhikitchen.orders.settings.service.SettingsValues;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The arithmetic of a bill. Tax is charged on food after the discount; the delivery fee is flat, waived
 * from the free-delivery threshold, and not taxed.
 */
record OrderTotals(BigDecimal subtotal, BigDecimal discount, BigDecimal tax, BigDecimal deliveryFee,
        BigDecimal total) {

    static OrderTotals of(SettingsValues settings, BigDecimal subtotal, BigDecimal discount) {
        BigDecimal food = money(subtotal);
        BigDecimal off = money(discount).min(food);
        BigDecimal tax = money(food.subtract(off).multiply(settings.taxRate()).movePointLeft(2));
        boolean free = settings.freeDeliveryThreshold() != null
                && food.compareTo(settings.freeDeliveryThreshold()) >= 0;
        BigDecimal fee = money(free ? BigDecimal.ZERO : settings.deliveryCharge());
        return new OrderTotals(food, off, tax, fee, food.subtract(off).add(tax).add(fee));
    }

    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
