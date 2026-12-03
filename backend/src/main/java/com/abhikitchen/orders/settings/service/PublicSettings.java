package com.abhikitchen.orders.settings.service;

import java.time.LocalTime;

/** What the apps may know. Until the admin saves settings, {@code configured} and {@code open} are false. */
public record PublicSettings(boolean configured, boolean open, boolean temporarilyClosed, LocalTime openingTime,
        LocalTime closingTime, String minOrderValue, String deliveryCharge, String freeDeliveryThreshold,
        Integer avgPrepTimeMin, String supportPhone, String supportEmail) {
}
