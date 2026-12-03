package com.abhikitchen.cart.repository;

import com.abhikitchen.cart.domain.CartItemAddon;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CartItemAddonRepository extends JpaRepository<CartItemAddon, CartItemAddon.Key> {

    List<CartItemAddon> findByCartItemId(UUID cartItemId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from CartItemAddon a where a.cartItemId = ?1")
    void deleteFor(UUID cartItemId);
}
