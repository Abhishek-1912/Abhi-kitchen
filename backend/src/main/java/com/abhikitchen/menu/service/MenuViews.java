package com.abhikitchen.menu.service;

import java.util.List;
import java.util.UUID;

public final class MenuViews {

    private MenuViews() {
    }

    public record Addon(UUID id, UUID groupId, String name, String price, boolean active) {
    }

    public record AddonGroup(UUID id, String name, int minSelect, int maxSelect, List<Addon> addons) {
    }

    public record Item(UUID id, UUID categoryId, String name, String description, String price, String imageUrl,
            boolean veg, boolean available, int preparationTimeMin, boolean featured) {
    }

    public record ItemDetail(Item item, List<AddonGroup> addonGroups) {
    }
}
