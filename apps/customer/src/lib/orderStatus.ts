import type { OrderStatus } from '@abhikitchen/api-client';

const LABELS: Record<OrderStatus, string> = {
  PENDING_PAYMENT: 'Waiting for payment',
  PLACED: 'Order placed',
  ACCEPTED: 'Accepted',
  REJECTED: 'Not accepted',
  PREPARING: 'Being cooked',
  READY_FOR_PICKUP: 'Ready',
  DELIVERY_ASSIGNED: 'Delivery partner assigned',
  PICKED_UP: 'Picked up',
  OUT_FOR_DELIVERY: 'On the way',
  DELIVERED: 'Delivered',
  CANCELLED: 'Cancelled',
  REFUND_PENDING: 'Refund in progress',
  REFUNDED: 'Refunded',
};

export const statusLabel = (status: OrderStatus) => LABELS[status] ?? status;

export type Tone = 'active' | 'success' | 'stopped';

export function statusTone(status: OrderStatus): Tone {
  if (status === 'DELIVERED') return 'success';
  return isLive(status) ? 'active' : 'stopped';
}

const LIVE: OrderStatus[] = [
  'PENDING_PAYMENT', 'PLACED', 'ACCEPTED', 'PREPARING', 'READY_FOR_PICKUP', 'DELIVERY_ASSIGNED', 'PICKED_UP', 'OUT_FOR_DELIVERY',
];

export const isLive = (status: OrderStatus) => LIVE.includes(status);

/** The journey a customer watches. Assigning a delivery partner happens while the food stays "ready". */
const JOURNEY: OrderStatus[] = ['PLACED', 'ACCEPTED', 'PREPARING', 'READY_FOR_PICKUP', 'PICKED_UP', 'DELIVERED'];

export interface Step {
  status: OrderStatus;
  label: string;
  state: 'done' | 'current' | 'todo';
}

export function trackingSteps(status: OrderStatus): Step[] {
  const reached: OrderStatus =
    status === 'DELIVERY_ASSIGNED' ? 'READY_FOR_PICKUP' : status === 'OUT_FOR_DELIVERY' ? 'PICKED_UP' : status;
  const at = JOURNEY.indexOf(reached);
  return JOURNEY.map((step, index) => ({
    status: step,
    label: statusLabel(step === 'PICKED_UP' && status === 'OUT_FOR_DELIVERY' ? status : step),
    state: status === 'DELIVERED' || index < at ? 'done' : index === at ? 'current' : 'todo',
  }));
}
