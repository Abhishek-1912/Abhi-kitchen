package com.abhikitchen.orders.repository;

import com.abhikitchen.orders.domain.OrderItem;
import com.abhikitchen.orders.domain.OrderStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {

    List<OrderItem> findByOrderIdOrderByCreatedAtAscIdAsc(UUID orderId);

    List<OrderItem> findByOrderIdIn(Collection<UUID> orderIds);

    @Query("select i.foodItemId from OrderItem i, Order o where o.id = i.orderId and o.status = ?1 "
            + "and o.createdAt >= ?2 group by i.foodItemId order by sum(i.quantity) desc, i.foodItemId")
    List<UUID> mostOrdered(OrderStatus status, Instant since, Pageable top);
}
