package com.abhikitchen.orders.service;

import java.util.UUID;

/**
 * Published inside the changing transaction; listeners that tell the outside world must wait for commit.
 * {@code previous} is null for a new order.
 */
public record OrderStatusChanged(UUID orderId, String previous, String status) {
}
