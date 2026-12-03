package com.abhikitchen.payments.repository;

import com.abhikitchen.payments.domain.PaymentWebhook;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentWebhookRepository extends JpaRepository<PaymentWebhook, UUID> {
    boolean existsByProviderEventId(String providerEventId);
}
