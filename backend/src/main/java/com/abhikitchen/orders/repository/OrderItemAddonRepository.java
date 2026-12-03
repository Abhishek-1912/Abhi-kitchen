package com.abhikitchen.orders.repository;

import com.abhikitchen.orders.domain.OrderItemAddon;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemAddonRepository extends JpaRepository<OrderItemAddon, UUID> {

    List<OrderItemAddon> findByOrderItemIdIn(Collection<UUID> orderItemIds);
}
