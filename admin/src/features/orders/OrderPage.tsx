import { dateTime, rupees, type StaffOrder } from '@abhikitchen/api-client';
import { useQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router';
import { Load, Notice, PageHeader } from '../../components/ui';
import { api } from '../../lib/api';
import { DELIVERY_STATUS, ORDER_STATUS } from '../../lib/labels';
import { useLiveOrders } from '../../lib/live';
import { useMe } from '../../lib/me';
import { OrderActions } from './OrderActions';
import { itemLine, PaymentCell, StatusBadge } from './OrderParts';

const mapLink = (point: { latitude: number; longitude: number }) => `https://www.google.com/maps/search/?api=1&query=${point.latitude},${point.longitude}`;
const ON_THE_ROAD = ['DELIVERY_ASSIGNED', 'PICKED_UP', 'OUT_FOR_DELIVERY'];

/** One order in full. Kitchen staff are sent only the food and the instructions. */
export function OrderPage() {
  const { id = '' } = useParams();
  const live = useLiveOrders();
  const me = useMe();
  const order = useQuery({ queryKey: ['admin', 'order', id], queryFn: () => api.admin.order(id), refetchInterval: live ? 30_000 : 10_000 });
  return (
    <Load query={order}>
      {(o) => (
        <>
          <PageHeader title={`Order ${o.orderNumber}`} subtitle={`Placed ${dateTime(o.placedAt)}`}>
            <Link className="btn quiet small" to={me.role === 'ADMIN' ? '/orders' : '/kitchen'}>Back</Link>
            <StatusBadge status={o.status} />
          </PageHeader>
          {o.reason ? <Notice tone="stopped">{o.reason}</Notice> : null}
          <OrderActions order={o} />
          <div className="cards wide">
            <section className="card">
              <h2>Food</h2>
              {o.items.map((item, i) => (
                <div className="row between" key={i}><span>{itemLine(item)}</span><span className="num">{rupees(item.lineTotal)}</span></div>
              ))}
              {o.instructions ? <p><strong>Instructions:</strong> {o.instructions}</p> : <p className="muted small">No instructions</p>}
            </section>
            {o.customer ? (
              <section className="card">
                <h2>Customer</h2>
                <Link to={`/customers/${o.customer.id}`}>{o.customer.name}</Link>
                <a href={`tel:${o.customer.phone}`}>{o.customer.phone}</a>
                {o.address ? (
                  <>
                    <p>{[o.address.houseNo, o.address.street, o.address.landmark, o.address.city, o.address.state, o.address.pincode].filter(Boolean).join(', ')}</p>
                    <a href={mapLink(o.address)} target="_blank" rel="noreferrer">Open in maps</a>
                  </>
                ) : null}
                <PaymentCell order={o} />
              </section>
            ) : null}
            {me.role === 'ADMIN' ? <DeliveryCard order={o} /> : null}
            {o.history ? (
              <section className="card">
                <h2>History</h2>
                {o.history.map((step, i) => (
                  <div className="row between" key={i}>
                    <span>{ORDER_STATUS[step.status][0]}{step.reason ? <span className="muted"> — {step.reason}</span> : null}</span>
                    <span className="small muted">{dateTime(step.at)}</span>
                  </div>
                ))}
              </section>
            ) : null}
          </div>
        </>
      )}
    </Load>
  );
}

function DeliveryCard({ order }: { order: StaffOrder }) {
  const moving = ON_THE_ROAD.includes(order.status);
  const tracking = useQuery({ queryKey: ['admin', 'tracking', order.id], queryFn: () => api.orders.tracking(order.id), enabled: moving, refetchInterval: 10_000 });
  const d = order.delivery;
  return (
    <section className="card">
      <h2>Delivery</h2>
      {!d ? <p className="muted">No partner has been asked yet.</p> : (
        <>
          <div className="row between"><strong>{d.partnerName ?? 'Partner'}</strong><span className="small muted">{DELIVERY_STATUS[d.status][0]}</span></div>
          {d.partnerPhone ? <a href={`tel:${d.partnerPhone}`}>{d.partnerPhone}</a> : null}
          <p className="small muted">Asked {dateTime(d.assignedAt)}{d.deliveredAt ? ` · delivered ${dateTime(d.deliveredAt)}` : ''}</p>
          {d.earning ? <p>Partner earns <span className="num">{rupees(d.earning)}</span></p> : null}
          {d.reason ? <p>Reason: {d.reason}</p> : null}
          {moving ? (
            tracking.data?.location
              ? <p>Last position {dateTime(tracking.data.location.recordedAt)} · <a href={mapLink(tracking.data.location)} target="_blank" rel="noreferrer">Open in maps</a></p>
              : <p className="muted small">No position received yet.</p>
          ) : null}
        </>
      )}
    </section>
  );
}
