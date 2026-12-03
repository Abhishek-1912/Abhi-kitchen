package com.abhikitchen.common.web;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Rupee amounts leave the API as strings with two decimals, so no client does float arithmetic on them. */
public final class Money {

    private Money() {
    }

    public static String format(BigDecimal amount) {
        return amount == null ? null : amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
