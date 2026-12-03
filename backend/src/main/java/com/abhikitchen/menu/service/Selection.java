package com.abhikitchen.menu.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * A dish with chosen add-ons, priced from the current menu. {@code problem} is null when it can be ordered.
 */
public record Selection(UUID foodItemId, String name, String imageUrl, BigDecimal unitPrice, List<Extra> extras,
        String problemCode, String problem) {

    public record Extra(UUID id, String name, BigDecimal price) {
    }

    public boolean orderable() {
        return problemCode == null;
    }
}
