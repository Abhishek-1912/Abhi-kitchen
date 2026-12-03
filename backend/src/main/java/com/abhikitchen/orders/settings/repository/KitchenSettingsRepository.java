package com.abhikitchen.orders.settings.repository;

import com.abhikitchen.orders.settings.domain.KitchenSettings;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KitchenSettingsRepository extends JpaRepository<KitchenSettings, UUID> {}
