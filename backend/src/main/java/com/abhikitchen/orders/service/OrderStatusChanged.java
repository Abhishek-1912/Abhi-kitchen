package com.abhikitchen.orders.service;

import java.util.UUID;

/** Published inside the changing transaction; listeners that tell the outside world must wait for commit. */
public record OrderStatusChanged(UUID orderId, String status) {
}
