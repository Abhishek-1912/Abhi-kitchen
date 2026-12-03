import { rupees } from '@abhikitchen/api-client';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { Empty, Load, Notice, PageHeader } from '../../components/ui';
import { api } from '../../lib/api';
import { useLiveOrders } from '../../lib/live';
import { OrderTable } from '../orders/OrderTable';

/** Screen 2: the figures of PRD 8.1 and the orders still in the kitchen. */
export function DashboardPage() {
  const live = useLiveOrders();
  const dashboard = useQuery({ queryKey: ['admin', 'dashboard'], queryFn: api.admin.dashboard, refetchInterval: live ? 60_000 : 15_000 });
  const board = useQuery({ queryKey: ['admin', 'board'], queryFn: api.admin.kitchenBoard, refetchInterval: live ? 60_000 : 15_000 });
  const settings = useQuery({ queryKey: ['admin', 'public-settings'], queryFn: api.settings.public, refetchInterval: 60_000 });
  const kitchen = settings.data;
  return (
    <>
      <PageHeader title="Dashboard" subtitle={live ? 'Updating live' : 'Checking every few seconds'}>
        {kitchen?.configured ? <span className={`badge ${kitchen.open ? 'success' : 'stopped'}`}>{kitchen.open ? 'Kitchen open' : 'Kitchen closed'}</span> : null}
      </PageHeader>
      {kitchen && !kitchen.configured ? <Notice>The kitchen takes no orders until its hours, location and charges are saved in <Link to="/settings">Settings</Link>.</Notice> : null}
      <Load query={dashboard}>
        {(d) => (
          <>
            <div className="cards">
              <Stat label="Today’s sales" value={rupees(d.todaySales)} />
              <Stat label="Today’s orders" value={d.todayOrders} />
              <Stat label="Pending" value={d.pendingOrders} />
              <Stat label="Accepted" value={d.acceptedOrders} />
              <Stat label="Preparing" value={d.preparingOrders} />
              <Stat label="Completed" value={d.completedOrders} />
              <Stat label="Cancelled" value={d.cancelledOrders} />
              <Stat label="Rejected" value={d.rejectedOrders} />
              <Stat label="Total orders" value={d.totalOrders} />
              <Stat label="Total sales" value={rupees(d.totalSales)} />
              <Stat label="Paid online" value={rupees(d.onlinePaid)} />
              <Stat label="Cash collected" value={rupees(d.cashCollected)} />
            </div>
            <h2>Delivery</h2>
            <div className="cards">
              <Stat label="Partners online" value={d.delivery.partnersOnline} />
              <Stat label="Waiting for a partner" value={d.delivery.waitingForPartner} />
              <Stat label="Assigned" value={d.delivery.assigned} />
              <Stat label="Picked up" value={d.delivery.pickedUp} />
              <Stat label="On the way" value={d.delivery.onTheWay} />
            </div>
          </>
        )}
      </Load>
      <h2>Orders in the kitchen</h2>
      <Load query={board}>
        {(orders) => orders.length === 0 ? <Empty title="Nothing waiting" message="New orders appear here." /> : <OrderTable orders={orders} />}
      </Load>
    </>
  );
}

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="card stat">
      <span className="small muted">{label}</span>
      <span className="value">{value}</span>
    </div>
  );
}
