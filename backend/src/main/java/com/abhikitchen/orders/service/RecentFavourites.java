package com.abhikitchen.orders.service;

import com.abhikitchen.menu.service.PopularDishes;
import com.abhikitchen.orders.domain.OrderStatus;
import com.abhikitchen.orders.repository.OrderItemRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Popularity is the number of portions delivered over the last 30 days. */
@Service
@Transactional(readOnly = true)
class RecentFavourites implements PopularDishes {

    private static final Duration WINDOW = Duration.ofDays(30);

    private final OrderItemRepository items;

    RecentFavourites(OrderItemRepository items) {
        this.items = items;
    }

    @Override
    public List<UUID> mostOrdered(int limit) {
        return items.mostOrdered(OrderStatus.DELIVERED, Instant.now().minus(WINDOW), PageRequest.of(0, limit));
    }
}
