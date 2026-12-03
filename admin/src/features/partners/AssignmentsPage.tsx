import { dateTime, rupees } from '@abhikitchen/api-client';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { Badge, Empty, Load, PageHeader, Table } from '../../components/ui';
import { api } from '../../lib/api';
import { useLiveOrders } from '../../lib/live';
import { OrderActions } from '../orders/OrderActions';
import { DeliveryCell, StatusBadge } from '../orders/OrderParts';

const DELIVERY_STAGES = ['READY_FOR_PICKUP', 'DELIVERY_ASSIGNED', 'PICKED_UP', 'OUT_FOR_DELIVERY'] as const;

/** The kitchen board stops at "ready", so each stage is asked for by name. Oldest first: it has waited longest. */
const delivering = async () => {
  const pages = await Promise.all(DELIVERY_STAGES.map((status) => api.admin.orders({ status, size: 100 })));
  return pages.flatMap((p) => p.items).sort((a, b) => a.placedAt.localeCompare(b.placedAt));
};

/** Screen 9: what is waiting for a partner and what is out with one. */

export function AssignmentsPage() {
  useLiveOrders();
  const waiting = useQuery({ queryKey: ['admin', 'delivering'], queryFn: delivering, refetchInterval: 15_000 });
  const partners = useQuery({ queryKey: ['admin', 'partners', 'all'], queryFn: () => api.admin.partners(0, 100), refetchInterval: 15_000 });
  const free = partners.data?.items.filter((p) => p.approvalStatus === 'APPROVED' && p.active && p.availability === 'ONLINE' && !p.onDelivery) ?? [];
  return (
    <>
      <PageHeader title="Delivery assignments" subtitle={partners.data ? `Free now: ${free.map((p) => p.name).join(', ') || 'no one'}` : undefined} />
      <Load query={waiting}>
        {(orders) =>
          orders.length === 0 ? <Empty title="Nothing to deliver right now" message="Orders appear here once the kitchen marks them ready." /> : (
            <Table columns={['Order', 'Deliver to', { label: 'Total', right: true }, 'Status', 'Delivery', 'Action']}>
              {orders.map((order) => (
                <tr key={order.id}>
                  <td><Link to={`/orders/${order.id}`} className="num">{order.orderNumber}</Link><div className="small muted">{dateTime(order.placedAt)}</div></td>
                  <td>{order.customer?.name ?? '—'}<div className="small muted">{[order.address?.street, order.address?.city].filter(Boolean).join(', ')}</div></td>
                  <td className="right num">{rupees(order.total)}</td>
                  <td><StatusBadge status={order.status} /></td>
                  <td>{order.delivery ? <DeliveryCell order={order} /> : <Badge label="No partner yet" tone="active" />}</td>
                  <td><OrderActions order={order} /></td>
                </tr>
              ))}
            </Table>
          )
        }
      </Load>
    </>
  );
}
