package com.abhikitchen.notifications.repository;

import com.abhikitchen.notifications.domain.Notification;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findByUserId(UUID userId, Pageable pageable);

    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

    boolean existsByUserIdAndOrderIdAndType(UUID userId, UUID orderId, String type);

    @Modifying
    @Query("delete from Notification n where n.userId = ?1")
    void deleteForUser(UUID userId);
}
