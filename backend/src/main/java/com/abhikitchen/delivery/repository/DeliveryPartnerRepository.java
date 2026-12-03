package com.abhikitchen.delivery.repository;

import com.abhikitchen.delivery.domain.DeliveryPartner;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, UUID> {}
