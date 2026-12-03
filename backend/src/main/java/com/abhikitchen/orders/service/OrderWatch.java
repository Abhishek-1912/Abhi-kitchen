package com.abhikitchen.orders.service;

import com.abhikitchen.orders.domain.Order;
import com.abhikitchen.orders.domain.OrderStatus;
import com.abhikitchen.orders.repository.OrderRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only facts about orders, for modules that react to them. */
@Service
@Transactional(readOnly = true)
public class OrderWatch {

    public record Fact(UUID id, UUID customerId, String orderNumber, String status) {
    }

    private final OrderRepository orders;

    OrderWatch(OrderRepository orders) {
        this.orders = orders;
    }

    public Optional<Fact> find(UUID orderId) {
        return orders.findById(orderId).map(OrderWatch::fact);
    }

    /** Orders placed before {@code time} that the kitchen has still neither accepted nor rejected. */
    public List<Fact> unacceptedSince(Instant time) {
        return orders.findByStatusAndCreatedAtBefore(OrderStatus.PLACED, time).stream()
                .map(OrderWatch::fact)
                .toList();
    }

    private static Fact fact(Order o) {
        return new Fact(o.getId(), o.getCustomerId(), o.getOrderNumber(), o.getStatus().name());
    }
}
