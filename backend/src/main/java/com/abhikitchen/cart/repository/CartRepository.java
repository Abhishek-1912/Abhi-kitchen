package com.abhikitchen.cart.repository;

import com.abhikitchen.cart.domain.Cart;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CartRepository extends JpaRepository<Cart, UUID> {

    Optional<Cart> findByCustomerId(UUID customerId);

    @Modifying
    @Query(value = "INSERT INTO carts (customer_id) VALUES (?1) ON CONFLICT (customer_id) DO NOTHING",
            nativeQuery = true)
    void createIfMissing(UUID customerId);

    /** Held until the transaction ends, so two requests cannot change one cart at once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.customerId = ?1")
    Optional<Cart> lockByCustomerId(UUID customerId);
}
