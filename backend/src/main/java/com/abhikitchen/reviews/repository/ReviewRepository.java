package com.abhikitchen.reviews.repository;

import com.abhikitchen.reviews.domain.Review;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ReviewRepository extends JpaRepository<Review, UUID> {

    boolean existsByOrderId(UUID orderId);

    Page<Review> findByCustomerId(UUID customerId, Pageable pageable);

    @Modifying
    @Query("update Review r set r.comment = null where r.customerId = ?1")
    void forgetComments(UUID customerId);
}
