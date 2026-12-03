package com.abhikitchen.payments.service;

import com.abhikitchen.common.error.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Razorpay is deliberately not connected yet. Everything that would need it refuses with this one answer;
 * nothing pretends that money moved.
 */
public final class OnlinePayments {

    private OnlinePayments() {
    }

    public static ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ONLINE_PAYMENT_UNAVAILABLE",
                "Online payment is not available yet. Please choose cash on delivery");
    }
}
