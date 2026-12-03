package com.abhikitchen.menu.repository;

import com.abhikitchen.menu.domain.FoodAddonGroup;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodAddonGroupRepository extends JpaRepository<FoodAddonGroup, UUID> {}
