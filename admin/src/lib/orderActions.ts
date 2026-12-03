import type { Me, StaffOrder } from '@abhikitchen/api-client';

export type OrderAction = 'accept' | 'reject' | 'prepare' | 'ready' | 'assign' | 'cancelDelivery' | 'cancel' | 'deliveryFailed';

/** What to offer for an order. The server applies the same rules and has the last word (PRD 4.3, 9). */
export function orderActions(order: StaffOrder, me: Me): OrderAction[] {
  const admin = me.role === 'ADMIN';
  const decides = admin || me.canAcceptRejectOrders;
  const when = (allowed: boolean, ...actions: OrderAction[]) => (allowed ? actions : []);
  switch (order.status) {
    case 'PENDING_PAYMENT':
      return when(admin, 'cancel');
    case 'PLACED':
      return [...when(decides, 'accept', 'reject'), ...when(admin, 'cancel')];
    case 'ACCEPTED':
      return ['prepare', ...when(admin, 'cancel')];
    case 'PREPARING':
      return ['ready'];
    case 'READY_FOR_PICKUP':
      return when(admin, 'assign', 'deliveryFailed');
    case 'DELIVERY_ASSIGNED': {
      const takeBack = order.delivery?.status === 'REQUESTED' || order.delivery?.status === 'ACCEPTED';
      return [...when(admin && takeBack, 'cancelDelivery'), ...when(admin, 'deliveryFailed')];
    }
    case 'PICKED_UP':
    case 'OUT_FOR_DELIVERY':
      return when(admin, 'deliveryFailed');
    default:
      return [];
  }
}
