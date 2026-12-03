package com.abhikitchen.cart.service;

import java.util.List;
import java.util.UUID;

/** Prices are recalculated from the current menu on every read. */
public record CartView(List<Line> items, int itemCount, String subtotal, boolean hasProblems) {

    public record Extra(UUID id, String name, String price) {
    }

    public record Line(UUID id, UUID foodItemId, String name, String imageUrl, int quantity, List<Extra> addons,
            String unitPrice, String lineTotal, boolean orderable, String problem) {
    }
}
