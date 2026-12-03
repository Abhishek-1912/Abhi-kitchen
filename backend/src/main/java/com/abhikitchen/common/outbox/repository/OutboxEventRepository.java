package com.abhikitchen.common.outbox.repository;

import com.abhikitchen.common.outbox.domain.OutboxEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {}
