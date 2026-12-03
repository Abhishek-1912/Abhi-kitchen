package com.abhikitchen.menu.repository;

import com.abhikitchen.menu.domain.FoodAddon;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodAddonRepository extends JpaRepository<FoodAddon, UUID> {
}
