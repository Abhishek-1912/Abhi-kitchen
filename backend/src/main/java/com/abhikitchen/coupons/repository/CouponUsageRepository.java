package com.abhikitchen.coupons.repository;

import com.abhikitchen.coupons.domain.CouponUsage;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CouponUsageRepository extends JpaRepository<CouponUsage, UUID> {

    long countByCouponId(UUID couponId);

    long countByCouponIdAndCustomerId(UUID couponId, UUID customerId);

    void deleteByOrderId(UUID orderId);
}
