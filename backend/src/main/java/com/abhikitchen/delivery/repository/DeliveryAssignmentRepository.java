package com.abhikitchen.delivery.repository;

import com.abhikitchen.delivery.domain.DeliveryAssignment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryAssignmentRepository extends JpaRepository<DeliveryAssignment, UUID> {
    List<DeliveryAssignment> findByOrderId(UUID orderId);
}
