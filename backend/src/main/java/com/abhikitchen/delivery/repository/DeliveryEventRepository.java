package com.abhikitchen.delivery.repository;

import com.abhikitchen.delivery.domain.DeliveryEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryEventRepository extends JpaRepository<DeliveryEvent, UUID> {}
