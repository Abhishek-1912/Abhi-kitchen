package com.abhikitchen.cart.service;

import com.abhikitchen.menu.service.Selection;

/** A cart line priced from the current menu, ready to become an order line. */
public record CheckoutLine(Selection selection, int quantity) {
}
