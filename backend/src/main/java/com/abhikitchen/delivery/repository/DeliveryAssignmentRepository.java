package com.abhikitchen.delivery.repository;

import com.abhikitchen.delivery.domain.AssignmentStatus;
import com.abhikitchen.delivery.domain.DeliveryAssignment;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DeliveryAssignmentRepository extends JpaRepository<DeliveryAssignment, UUID> {

    /** Read without loading the entity, so it is loaded fresh after the order has been locked. */
    @Query("select a.orderId from DeliveryAssignment a where a.id = ?1 and a.partnerId = ?2")
    Optional<UUID> orderIdOf(UUID id, UUID partnerId);

    List<DeliveryAssignment> findByPartnerIdAndStatusInOrderByCreatedAtAsc(UUID partnerId,
            Collection<AssignmentStatus> statuses);

    Page<DeliveryAssignment> findByPartnerIdAndStatusIn(UUID partnerId, Collection<AssignmentStatus> statuses,
            Pageable pageable);

    boolean existsByPartnerIdAndStatusIn(UUID partnerId, Collection<AssignmentStatus> statuses);

    Optional<DeliveryAssignment> findByOrderIdAndStatusIn(UUID orderId, Collection<AssignmentStatus> statuses);

    Optional<DeliveryAssignment> findFirstByOrderIdOrderByCreatedAtDescIdDesc(UUID orderId);
}
