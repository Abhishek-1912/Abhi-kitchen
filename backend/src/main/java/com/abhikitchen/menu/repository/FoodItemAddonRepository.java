package com.abhikitchen.menu.repository;

import com.abhikitchen.menu.domain.FoodItemAddon;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface FoodItemAddonRepository extends JpaRepository<FoodItemAddon, FoodItemAddon.Key> {

    List<FoodItemAddon> findByFoodItemIdIn(Collection<UUID> foodItemIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from FoodItemAddon l where l.foodItemId = ?1")
    void unlinkAll(UUID foodItemId);
}
