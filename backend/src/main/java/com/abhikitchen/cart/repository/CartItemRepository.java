package com.abhikitchen.cart.repository;

import com.abhikitchen.cart.domain.CartItem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItem, UUID> {

    List<CartItem> findByCartId(UUID cartId);

    List<CartItem> findByCartIdOrderByCreatedAtAscIdAsc(UUID cartId);

    Optional<CartItem> findByIdAndCartId(UUID id, UUID cartId);
}
