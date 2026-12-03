package com.abhikitchen.orders.service;

import static com.abhikitchen.orders.domain.OrderStatus.ACCEPTED;
import static com.abhikitchen.orders.domain.OrderStatus.CANCELLED;
import static com.abhikitchen.orders.domain.OrderStatus.DELIVERED;
import static com.abhikitchen.orders.domain.OrderStatus.DELIVERY_ASSIGNED;
import static com.abhikitchen.orders.domain.OrderStatus.OUT_FOR_DELIVERY;
import static com.abhikitchen.orders.domain.OrderStatus.PENDING_PAYMENT;
import static com.abhikitchen.orders.domain.OrderStatus.PICKED_UP;
import static com.abhikitchen.orders.domain.OrderStatus.PLACED;
import static com.abhikitchen.orders.domain.OrderStatus.PREPARING;
import static com.abhikitchen.orders.domain.OrderStatus.READY_FOR_PICKUP;
import static com.abhikitchen.orders.domain.OrderStatus.REFUNDED;
import static com.abhikitchen.orders.domain.OrderStatus.REFUND_PENDING;
import static com.abhikitchen.orders.domain.OrderStatus.REJECTED;

import com.abhikitchen.orders.domain.OrderStatus;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** The only moves an order may make (Step 1 state diagram). */
final class OrderTransitions {

    static final Set<OrderStatus> ACTIVE = EnumSet.of(PENDING_PAYMENT, PLACED, ACCEPTED, PREPARING,
            READY_FOR_PICKUP, DELIVERY_ASSIGNED, PICKED_UP, OUT_FOR_DELIVERY);
    static final Set<OrderStatus> COMPLETED = EnumSet.of(DELIVERED);
    static final Set<OrderStatus> ENDED_UNDELIVERED = EnumSet.of(CANCELLED, REJECTED, REFUND_PENDING, REFUNDED);
    static final Set<OrderStatus> KITCHEN_BOARD = EnumSet.of(PLACED, ACCEPTED, PREPARING, READY_FOR_PICKUP);

    private static final Map<OrderStatus, Set<OrderStatus>> NEXT = Map.ofEntries(
            Map.entry(PENDING_PAYMENT, EnumSet.of(PLACED, CANCELLED)),
            Map.entry(PLACED, EnumSet.of(ACCEPTED, REJECTED, CANCELLED)),
            Map.entry(ACCEPTED, EnumSet.of(PREPARING, CANCELLED)),
            Map.entry(PREPARING, EnumSet.of(READY_FOR_PICKUP)),
            Map.entry(READY_FOR_PICKUP, EnumSet.of(DELIVERY_ASSIGNED)),
            Map.entry(DELIVERY_ASSIGNED, EnumSet.of(READY_FOR_PICKUP, PICKED_UP)),
            Map.entry(PICKED_UP, EnumSet.of(OUT_FOR_DELIVERY)),
            Map.entry(OUT_FOR_DELIVERY, EnumSet.of(DELIVERED)),
            Map.entry(DELIVERED, EnumSet.noneOf(OrderStatus.class)),
            Map.entry(REJECTED, EnumSet.of(REFUND_PENDING)),
            Map.entry(CANCELLED, EnumSet.of(REFUND_PENDING)),
            Map.entry(REFUND_PENDING, EnumSet.of(REFUNDED)),
            Map.entry(REFUNDED, EnumSet.noneOf(OrderStatus.class)));

    private static final Set<OrderStatus> UNDELIVERABLE_FROM =
            EnumSet.of(READY_FOR_PICKUP, DELIVERY_ASSIGNED, PICKED_UP, OUT_FOR_DELIVERY);

    private OrderTransitions() {
    }

    static boolean allowed(OrderStatus from, OrderStatus to) {
        return NEXT.get(from).contains(to);
    }

    /**
     * Cooked food that cannot be delivered. Kept apart from {@code allowed}: ending such an order also has to
     * end its delivery, so the ordinary cancel must not be able to do it.
     */
    static boolean mayFailDelivery(OrderStatus status) {
        return UNDELIVERABLE_FROM.contains(status);
    }

    static boolean customerMayCancel(OrderStatus status) {
        return status == PENDING_PAYMENT || status == PLACED;
    }
}
