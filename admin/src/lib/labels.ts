import type { AssignmentStatus, OrderStatus } from '@abhikitchen/api-client';

export type Tone = 'neutral' | 'active' | 'success' | 'stopped' | 'info';

export const ORDER_STATUS: Record<OrderStatus, [label: string, tone: Tone]> = {
  PENDING_PAYMENT: ['Awaiting payment', 'neutral'],
  PLACED: ['New', 'active'],
  ACCEPTED: ['Accepted', 'info'],
  PREPARING: ['Preparing', 'info'],
  READY_FOR_PICKUP: ['Ready for pickup', 'active'],
  DELIVERY_ASSIGNED: ['Partner assigned', 'info'],
  PICKED_UP: ['Picked up', 'info'],
  OUT_FOR_DELIVERY: ['On the way', 'info'],
  DELIVERED: ['Delivered', 'success'],
  REJECTED: ['Rejected', 'stopped'],
  CANCELLED: ['Cancelled', 'stopped'],
  REFUND_PENDING: ['Refund pending', 'active'],
  REFUNDED: ['Refunded', 'neutral'],
};

export const DELIVERY_STATUS: Record<AssignmentStatus, [label: string, tone: Tone]> = {
  REQUESTED: ['Waiting for partner', 'active'],
  ACCEPTED: ['Partner accepted', 'info'],
  PICKED_UP: ['Picked up', 'info'],
  OUT_FOR_DELIVERY: ['On the way', 'info'],
  DELIVERED: ['Delivered', 'success'],
  REJECTED: ['Declined by partner', 'stopped'],
  CANCELLED: ['Taken back', 'neutral'],
  FAILED: ['Could not be delivered', 'stopped'],
};

export const PAYMENT_METHOD: Record<string, string> = { COD: 'Cash on delivery', UPI: 'UPI', CARD: 'Card' };

export const cashStatus = (status: string | null) =>
  status === 'RECONCILED' ? 'Cash reconciled' : status === 'COLLECTED' ? 'Cash collected' : status === 'PENDING' ? 'Cash not yet collected' : '';
