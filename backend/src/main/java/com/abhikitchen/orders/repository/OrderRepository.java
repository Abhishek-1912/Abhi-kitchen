package com.abhikitchen.orders.repository;

import com.abhikitchen.orders.domain.Order;
import com.abhikitchen.orders.domain.OrderStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByCustomerIdAndIdempotencyKey(UUID customerId, String idempotencyKey);

    Page<Order> findByCustomerId(UUID customerId, Pageable pageable);

    Page<Order> findByCustomerIdAndStatusIn(UUID customerId, Collection<OrderStatus> statuses, Pageable pageable);

    boolean existsByCustomerIdAndStatusIn(UUID customerId, Collection<OrderStatus> statuses);

    boolean existsByIdAndCustomerId(UUID id, UUID customerId);

    Page<Order> findByStatusInAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(Collection<OrderStatus> statuses,
            Instant from, Instant to, Pageable pageable);

    List<Order> findByStatusAndCreatedAtBefore(OrderStatus status, Instant before);

    List<Order> findByStatusInOrderByCreatedAtAsc(Collection<OrderStatus> statuses);

    /** Status changes to one order happen one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = ?1")
    Optional<Order> lockById(UUID id);

    @Query(value = "select nextval('order_number_seq')", nativeQuery = true)
    long nextNumber();
}
