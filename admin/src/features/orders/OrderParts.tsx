import { cashStatus, DELIVERY_STATUS, ORDER_STATUS, PAYMENT_METHOD } from '../../lib/labels';
import { rupees, type OrderStatus, type StaffOrder } from '@abhikitchen/api-client';
import { Badge } from '../../components/ui';

export function StatusBadge({ status }: { status: OrderStatus }) {
  const [label, tone] = ORDER_STATUS[status];
  return <Badge label={label} tone={tone} />;
}

export const itemLine = (item: StaffOrder['items'][number]) =>
  `${item.quantity} × ${item.name}${item.addons.length ? ` (${item.addons.map((a) => a.name).join(', ')})` : ''}`;

export function PaymentCell({ order }: { order: StaffOrder }) {
  if (!order.total) return null;
  return (
    <div>
      <div className="num">{rupees(order.total)}</div>
      <div className="small muted">{order.paymentMethod ? PAYMENT_METHOD[order.paymentMethod] : ''} {order.payment?.codStatus ? `· ${cashStatus(order.payment.codStatus)}` : ''}</div>
    </div>
  );
}

export function DeliveryCell({ order }: { order: StaffOrder }) {
  if (!order.delivery) return <span className="muted small">{order.status === 'READY_FOR_PICKUP' ? 'Unassigned' : '—'}</span>;
  const [label, tone] = DELIVERY_STATUS[order.delivery.status];
  return (
    <div className="stack tight">
      <span>{order.delivery.partnerName ?? 'Partner'}</span>
      <span><Badge label={label} tone={tone} /></span>
    </div>
  );
}
