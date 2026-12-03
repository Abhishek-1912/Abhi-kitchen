package com.abhikitchen.notifications.repository;

import com.abhikitchen.notifications.domain.NotificationToken;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationTokenRepository extends JpaRepository<NotificationToken, UUID> {}
