package com.abhikitchen.orders.service;

import java.util.Optional;
import java.util.UUID;

/** Answered by the delivery module, so that orders need not depend on it. */
public interface OrderDeliveries {

    /** The newest assignment of an order, whatever became of it. */
    Optional<OrderViews.Delivery> latestFor(UUID orderId);
}
