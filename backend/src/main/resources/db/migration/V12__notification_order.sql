-- Which order a notification is about, so tapping it can open that order.
ALTER TABLE notifications ADD COLUMN order_id UUID REFERENCES orders(id);
-- The alert about an unaccepted order is raised once per person.
CREATE UNIQUE INDEX uq_notification_unaccepted ON notifications (user_id, order_id)
    WHERE type = 'ORDER_UNACCEPTED';
