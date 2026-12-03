package com.abhikitchen.orders.service;

import com.abhikitchen.orders.repository.OrderRepository;
import com.abhikitchen.payments.service.PaymentOrders;
import com.abhikitchen.payments.service.PaymentViews;
import com.abhikitchen.users.service.UserAccounts;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Names the order and customer behind a payment, for the admin's payment list. */
@Component
class PaymentOrderRefs implements PaymentOrders {

    private final OrderRepository orders;
    private final UserAccounts accounts;

    PaymentOrderRefs(OrderRepository orders, UserAccounts accounts) {
        this.orders = orders;
        this.accounts = accounts;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentViews.OrderRef> orderRef(UUID orderId) {
        return orders.findById(orderId).map(o -> new PaymentViews.OrderRef(o.getOrderNumber(),
                accounts.findById(o.getCustomerId())
                        .map(a -> new PaymentViews.Customer(a.name(), a.phone()))
                        .orElse(null)));
    }
}
