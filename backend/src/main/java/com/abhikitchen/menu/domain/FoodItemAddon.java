package com.abhikitchen.menu.domain;

import com.abhikitchen.common.persistence.TimestampedEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "food_item_addons")
@IdClass(FoodItemAddon.Key.class)
public class FoodItemAddon extends TimestampedEntity {

    @Id
    private UUID foodItemId;

    @Id
    private UUID addonId;

    public UUID getFoodItemId() {
        return foodItemId;
    }

    public void setFoodItemId(UUID foodItemId) {
        this.foodItemId = foodItemId;
    }

    public UUID getAddonId() {
        return addonId;
    }

    public void setAddonId(UUID addonId) {
        this.addonId = addonId;
    }

    public record Key(UUID foodItemId, UUID addonId) implements Serializable {
    }
}
