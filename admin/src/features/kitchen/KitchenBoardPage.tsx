import type { OrderStatus, StaffOrder } from '@abhikitchen/api-client';
import { useQuery } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import { Load, PageHeader } from '../../components/ui';
import { api } from '../../lib/api';
import { useLiveOrders } from '../../lib/live';
import { OrderActions } from '../orders/OrderActions';
import { itemLine } from '../orders/OrderParts';

const COLUMNS: [status: OrderStatus, title: string][] = [
  ['PLACED', 'New'],
  ['ACCEPTED', 'Accepted'],
  ['PREPARING', 'Preparing'],
  ['READY_FOR_PICKUP', 'Ready for pickup'],
];

/** Screen 4: what the kitchen still has to deal with, longest waiting first. */
export function KitchenBoardPage() {
  const live = useLiveOrders();
  const board = useQuery({ queryKey: ['admin', 'board'], queryFn: api.admin.kitchenBoard, refetchInterval: live ? 60_000 : 10_000 });
  const now = useNow();
  return (
    <>
      <PageHeader title="Kitchen board" subtitle={live ? 'Updating live' : 'Checking every few seconds'} />
      <Load query={board}>
        {(orders) => (
          <div className="board">
            {COLUMNS.map(([status, title]) => {
              const here = orders.filter((o) => o.status === status);
              return (
                <section className="column" key={status} aria-label={title}>
                  <h2>{title} <span className="muted num">{here.length}</span></h2>
                  {here.length === 0 ? <p className="muted small">Nothing here</p> : here.map((o) => <Ticket key={o.id} order={o} now={now} />)}
                </section>
              );
            })}
          </div>
        )}
      </Load>
    </>
  );
}

function Ticket({ order, now }: { order: StaffOrder; now: number }) {
  const minutes = Math.max(0, Math.floor((now - new Date(order.placedAt).getTime()) / 60_000));
  return (
    <article className="card">
      <div className="row between">
        <Link to={`/orders/${order.id}`} className="num">{order.orderNumber}</Link>
        <span className="small muted">{minutes < 90 ? `${minutes} min` : `${Math.floor(minutes / 60)} h`} ago</span>
      </div>
      {order.items.map((item, i) => <div key={i}>{itemLine(item)}</div>)}
      {order.instructions ? <p className="small"><strong>Note:</strong> {order.instructions}</p> : null}
      {order.status === 'READY_FOR_PICKUP' && order.delivery?.reason ? <p className="small muted">Last request: {order.delivery.reason}</p> : null}
      <OrderActions order={order} />
    </article>
  );
}

function useNow() {
  const [now, setNow] = useState(Date.now);
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 30_000);
    return () => clearInterval(timer);
  }, []);
  return now;
}
