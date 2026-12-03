package com.abhikitchen.orders.service;

import static com.abhikitchen.orders.domain.OrderStatus.ACCEPTED;
import static com.abhikitchen.orders.domain.OrderStatus.CANCELLED;
import static com.abhikitchen.orders.domain.OrderStatus.DELIVERED;
import static com.abhikitchen.orders.domain.OrderStatus.PLACED;
import static com.abhikitchen.orders.domain.OrderStatus.PREPARING;
import static com.abhikitchen.orders.domain.OrderStatus.READY_FOR_PICKUP;
import static org.assertj.core.api.Assertions.assertThat;

import com.abhikitchen.orders.domain.OrderStatus;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class OrderTransitionsTest {

    @Test
    void ordersCannotSkipSteps() {
        assertThat(OrderTransitions.allowed(PLACED, ACCEPTED)).isTrue();
        assertThat(OrderTransitions.allowed(PLACED, PREPARING)).isFalse();
        assertThat(OrderTransitions.allowed(PREPARING, CANCELLED)).isFalse();
        assertThat(OrderTransitions.allowed(READY_FOR_PICKUP, DELIVERED)).isFalse();
    }

    @Test
    void nothingFollowsDelivery() {
        assertThat(Arrays.stream(OrderStatus.values()))
                .noneMatch(next -> OrderTransitions.allowed(DELIVERED, next));
    }

    @Test
    void customersCancelOnlyBeforeTheKitchenAccepts() {
        assertThat(OrderTransitions.customerMayCancel(PLACED)).isTrue();
        assertThat(OrderTransitions.customerMayCancel(ACCEPTED)).isFalse();
    }
}
