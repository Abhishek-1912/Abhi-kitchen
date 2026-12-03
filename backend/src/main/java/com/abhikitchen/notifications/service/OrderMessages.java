package com.abhikitchen.notifications.service;

import java.util.Optional;

/** What the customer is told at each step (PRD 5.9). */
final class OrderMessages {

    record Message(String title, String text) {
    }

    private OrderMessages() {
    }

    static Optional<Message> forChange(String orderNumber, String previous, String status) {
        // A declined or withdrawn delivery returns the order to "ready"; the customer has heard that already.
        if ("READY_FOR_PICKUP".equals(status) && "DELIVERY_ASSIGNED".equals(previous)) {
            return Optional.empty();
        }
        Message message = switch (status) {
            case "PLACED" -> new Message("Order placed", "We have received your order");
            case "ACCEPTED" -> new Message("Order accepted", "The kitchen has accepted your order");
            case "PREPARING" -> new Message("Cooking now", "Your food is being prepared");
            case "READY_FOR_PICKUP" -> new Message("Food ready", "Your food is ready for pickup");
            case "DELIVERY_ASSIGNED" -> new Message("Delivery partner assigned", "A delivery partner is assigned");
            case "PICKED_UP" -> new Message("Order picked up", "Your food has been picked up");
            case "OUT_FOR_DELIVERY" -> new Message("On the way", "Your order is out for delivery");
            case "DELIVERED" -> new Message("Delivered", "Your order has been delivered. Enjoy your meal");
            case "CANCELLED" -> new Message("Order cancelled", "Your order was cancelled");
            case "REJECTED" -> new Message("Order not accepted", "The kitchen could not accept your order");
            case "REFUND_PENDING" -> new Message("Refund started", "Your refund is being processed");
            case "REFUNDED" -> new Message("Refunded", "Your refund is complete");
            default -> null;
        };
        return Optional.ofNullable(message)
                .map(m -> new Message(m.title(), orderNumber + ": " + m.text()));
    }
}
