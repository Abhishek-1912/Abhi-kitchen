package com.abhikitchen.orders.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.abhikitchen.orders.settings.service.SettingsValues;
import java.math.BigDecimal;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class OrderTotalsTest {

    private static final SettingsValues SETTINGS = new SettingsValues(LocalTime.of(11, 0), LocalTime.of(23, 0),
            false, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ZERO, 20, money("30"),
            money("500"), money("5"), null, null);

    @Test
    void taxIsOnFoodAfterDiscountAndNotOnDelivery() {
        OrderTotals t = OrderTotals.of(SETTINGS, money("333.33"), money("33.33"));
        assertThat(t.tax()).isEqualByComparingTo("15.00");
        assertThat(t.total()).isEqualByComparingTo("345.00");
    }

    @Test
    void deliveryIsFreeFromTheThreshold() {
        assertThat(OrderTotals.of(SETTINGS, money("499.99"), BigDecimal.ZERO).deliveryFee())
                .isEqualByComparingTo("30");
        assertThat(OrderTotals.of(SETTINGS, money("500"), money("100")).deliveryFee()).isEqualByComparingTo("0");
    }

    @Test
    void aDiscountNeverExceedsTheFood() {
        assertThat(OrderTotals.of(SETTINGS, money("100"), money("150")).total()).isEqualByComparingTo("30");
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
