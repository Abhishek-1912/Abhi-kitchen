package com.abhikitchen.payments.service;

import java.util.UUID;

/** Answered by the orders module, so that payments need not depend on it. */
public interface OrderOwnership {

    boolean owns(UUID customerId, UUID orderId);
}
