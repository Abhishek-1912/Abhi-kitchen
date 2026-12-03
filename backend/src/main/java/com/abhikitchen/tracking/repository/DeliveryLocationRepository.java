package com.abhikitchen.tracking.repository;

import com.abhikitchen.tracking.domain.DeliveryLocation;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryLocationRepository extends JpaRepository<DeliveryLocation, UUID> {}
