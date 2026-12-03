package com.abhikitchen.delivery.service;

import java.util.UUID;

/** A partner has been asked to deliver an order. */
public record DeliveryOffered(UUID partnerUserId, UUID orderId) {
}
