package com.abhikitchen.notifications.repository;

import com.abhikitchen.notifications.domain.NotificationToken;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationTokenRepository extends JpaRepository<NotificationToken, UUID> {

    Optional<NotificationToken> findByDeviceToken(String deviceToken);

    @Modifying
    @Query("delete from NotificationToken t where t.userId = ?1")
    void deleteForUser(UUID userId);
}
