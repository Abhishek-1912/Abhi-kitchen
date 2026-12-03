package com.abhikitchen.delivery.repository;

import com.abhikitchen.delivery.domain.DeliveryProviderConfig;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryProviderConfigRepository extends JpaRepository<DeliveryProviderConfig, UUID> {}
