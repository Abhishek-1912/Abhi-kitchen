package com.abhikitchen.payments.service;

import java.util.Optional;
import java.util.UUID;

/** Answered by the orders module, so that payments need not depend on it. */
public interface PaymentOrders {

    Optional<PaymentViews.OrderRef> orderRef(UUID orderId);
}
