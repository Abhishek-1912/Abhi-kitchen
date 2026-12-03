package com.abhikitchen.tracking.service;

import com.abhikitchen.orders.service.OrderStatusChanged;
import java.util.UUID;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Tells connected screens what changed, only after the change is committed. */
@Component
class TrackingBroadcaster {

    private final SimpMessagingTemplate messages;

    TrackingBroadcaster(SimpMessagingTemplate messages) {
        this.messages = messages;
    }

    @TransactionalEventListener
    void onStatus(OrderStatusChanged event) {
        messages.convertAndSend(orderTopic(event.orderId()),
                new TrackingViews.Update("STATUS", event.orderId(), event.status(), null));
        messages.convertAndSend(TrackingTopics.KITCHEN,
                new TrackingViews.KitchenUpdate(event.orderId(), event.status()));
    }

    @TransactionalEventListener
    void onLocation(LocationRecorded event) {
        messages.convertAndSend(orderTopic(event.orderId()),
                new TrackingViews.Update("LOCATION", event.orderId(), null, event.position()));
    }

    private static String orderTopic(UUID orderId) {
        return "/topic/orders/" + orderId + "/tracking";
    }
}
