package com.abhikitchen.orders.service;

import com.abhikitchen.cart.service.CartService;
import com.abhikitchen.cart.service.CartView;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.menu.service.MenuPricing;
import com.abhikitchen.menu.service.Selection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Adds an earlier order to the cart at today's prices. Not one transaction on purpose: a dish that can no
 * longer be added is reported and the rest still go in.
 */
@Service
public class ReorderService {

    public record Reordered(CartView cart, List<String> skipped) {
    }

    private final CustomerOrderService orders;
    private final CartService cart;
    private final MenuPricing menu;

    ReorderService(CustomerOrderService orders, CartService cart, MenuPricing menu) {
        this.orders = orders;
        this.cart = cart;
        this.menu = menu;
    }

    public Reordered reorder(UUID customerId, UUID orderId) {
        List<String> skipped = new ArrayList<>();
        for (CustomerOrderService.PastLine line : orders.pastLines(customerId, orderId)) {
            Selection selection = menu.price(line.foodItemId(), line.addonIds());
            if (!selection.orderable()) {
                skipped.add(line.name() + ": " + selection.problem());
                continue;
            }
            try {
                cart.add(customerId, line.foodItemId(), line.quantity(), line.addonIds());
            } catch (ApiException e) {
                skipped.add(line.name() + ": " + e.getMessage());
            }
        }
        return new Reordered(cart.view(customerId), skipped);
    }
}
