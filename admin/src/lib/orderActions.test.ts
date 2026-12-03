import type { AssignmentStatus, Me, OrderStatus, StaffOrder } from '@abhikitchen/api-client';
import { describe, expect, it } from 'vitest';
import { orderActions } from './orderActions';

const order = (status: OrderStatus, delivery?: AssignmentStatus) =>
  ({ status, delivery: delivery ? { status: delivery } : null }) as StaffOrder;
const admin = { role: 'ADMIN', canAcceptRejectOrders: false } as Me;
const cook = { role: 'KITCHEN_STAFF', canAcceptRejectOrders: false } as Me;
const lead = { role: 'KITCHEN_STAFF', canAcceptRejectOrders: true } as Me;

describe('what can be done with an order', () => {
  it('lets the admin accept, reject or cancel a new order', () => {
    expect(orderActions(order('PLACED'), admin)).toEqual(['accept', 'reject', 'cancel']);
  });

  it('lets kitchen staff decide on new orders only with that permission, and never cancel', () => {
    expect(orderActions(order('PLACED'), cook)).toEqual([]);
    expect(orderActions(order('PLACED'), lead)).toEqual(['accept', 'reject']);
    expect(orderActions(order('ACCEPTED'), cook)).toEqual(['prepare']);
    expect(orderActions(order('PREPARING'), cook)).toEqual(['ready']);
    expect(orderActions(order('READY_FOR_PICKUP'), lead)).toEqual([]);
  });

  it('offers assignment once food is ready, and a way to end an order that cannot be delivered', () => {
    expect(orderActions(order('READY_FOR_PICKUP'), admin)).toEqual(['assign', 'deliveryFailed']);
    expect(orderActions(order('READY_FOR_PICKUP', 'REJECTED'), admin)).toEqual(['assign', 'deliveryFailed']);
  });

  it('lets a delivery be taken back only before pickup', () => {
    expect(orderActions(order('DELIVERY_ASSIGNED', 'REQUESTED'), admin)).toEqual(['cancelDelivery', 'deliveryFailed']);
    expect(orderActions(order('PICKED_UP', 'PICKED_UP'), admin)).toEqual(['deliveryFailed']);
    expect(orderActions(order('OUT_FOR_DELIVERY', 'OUT_FOR_DELIVERY'), admin)).toEqual(['deliveryFailed']);
  });

  it('offers nothing once an order has ended', () => {
    for (const status of ['DELIVERED', 'CANCELLED', 'REJECTED'] as const) expect(orderActions(order(status), admin)).toEqual([]);
  });
});
