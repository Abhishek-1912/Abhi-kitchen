package com.abhikitchen.cart.domain;

import com.abhikitchen.common.persistence.TimestampedEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "cart_item_addons")
@IdClass(CartItemAddon.Key.class)
public class CartItemAddon extends TimestampedEntity {

    @Id
    private UUID cartItemId;

    @Id
    private UUID addonId;

    public UUID getCartItemId() {
        return cartItemId;
    }

    public void setCartItemId(UUID cartItemId) {
        this.cartItemId = cartItemId;
    }

    public UUID getAddonId() {
        return addonId;
    }

    public void setAddonId(UUID addonId) {
        this.addonId = addonId;
    }

    public record Key(UUID cartItemId, UUID addonId) implements Serializable {
    }
}
