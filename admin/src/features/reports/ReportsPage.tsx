import { date, rupees, type Period } from '@abhikitchen/api-client';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Columns } from '../../components/Columns';
import { Empty, Input, Load, Notice, PageHeader, Select, Table } from '../../components/ui';
import { api } from '../../lib/api';
import { istDay } from '../../lib/forms';
import { ORDER_STATUS, PAYMENT_METHOD } from '../../lib/labels';
import { bucketStarts, type Grouping } from '../../lib/series';

const onDay = (day: string) => date(`${day}T00:00:00+05:30`);
const count = (value: number) => value.toLocaleString('en-IN');

/** Screen 13: the reports of PRD 8.5, for whole days in Indian time. */
export function ReportsPage() {
  const [range, setRange] = useState(() => ({ from: istDay(-29), to: istDay() }));
  const [groupBy, setGroupBy] = useState<Grouping>('day');
  const bad = !range.from || !range.to || range.to < range.from;
  return (
    <>
      <PageHeader title="Reports" />
      <div className="row">
        <Input label="From" type="date" value={range.from} onChange={(from) => setRange((r) => ({ ...r, from }))} />
        <Input label="To" type="date" value={range.to} onChange={(to) => setRange((r) => ({ ...r, to }))} />
        <Select label="Group sales by" value={groupBy} onChange={(v) => setGroupBy(v as Grouping)}>
          <option value="day">Day</option>
          <option value="week">Week</option>
          <option value="month">Month</option>
        </Select>
      </div>
      {bad ? <Notice tone="stopped">Choose a start date on or before the end date.</Notice> : (
        <>
          <Sales period={range} groupBy={groupBy} />
          <Orders period={range} />
          <Popular period={range} />
          <Payments period={range} />
          <Delivery period={range} />
        </>
      )}
    </>
  );
}

const report = <T,>(name: string, key: unknown[], queryFn: () => Promise<T>) => ({ queryKey: ['admin', 'report', name, ...key], queryFn, placeholderData: keepPreviousData });

function Sales({ period, groupBy }: { period: Period; groupBy: Grouping }) {
  const sales = useQuery(report('sales', [period, groupBy], () => api.admin.salesReport(period, groupBy)));
  return (
    <>
      <h2>Sales</h2>
      <Load query={sales}>
        {(found) => {
          if (found.rows.length === 0) return <Empty title="No delivered orders in this period" />;
          const rows = new Map(found.rows.map((r) => [r.starting, r]));
          const label = (start: string) => (found.groupBy === 'week' ? `Week of ${onDay(start)}` : found.groupBy === 'month' ? onDay(start).slice(2) : onDay(start));
          return (
            <>
              <p>{rupees(found.sales)} from {count(found.orders)} delivered {found.orders === 1 ? 'order' : 'orders'}.</p>
              <Columns
                title={`Sales by ${found.groupBy}`}
                axis={(v) => `₹${count(v)}`}
                columns={bucketStarts(found.from, found.to, found.groupBy).map((start) => ({ key: start, label: label(start), value: Number(rows.get(start)?.sales ?? 0), text: rupees(rows.get(start)?.sales ?? '0') }))}
              />
              <Table columns={[found.groupBy === 'day' ? 'Day' : found.groupBy === 'week' ? 'Week' : 'Month', ...['Orders', 'Items', 'Discount', 'Tax', 'Delivery fees', 'Total'].map((name) => ({ label: name, right: true }))]}>
                {found.rows.map((r) => (
                  <tr key={r.starting}>
                    <td>{label(r.starting)}</td>
                    {[count(r.orders), rupees(r.subtotal), rupees(r.discount), rupees(r.tax), rupees(r.deliveryFee), rupees(r.sales)].map((value, i) => <td key={i} className="right num">{value}</td>)}
                  </tr>
                ))}
              </Table>
            </>
          );
        }}
      </Load>
    </>
  );
}

function Orders({ period }: { period: Period }) {
  const orders = useQuery(report('orders', [period], () => api.admin.orderReport(period)));
  return (
    <>
      <h2>Orders</h2>
      <Load query={orders}>
        {(found) => {
          if (found.orders === 0) return <Empty title="No orders in this period" />;
          const days = new Map(found.byDay.map((d) => [d.day, d.orders]));
          return (
            <>
              <div className="cards">
                {[['Orders placed', count(found.orders)], ['Delivered', count(found.delivered)], ['Cancelled or rejected', count(found.cancelledOrRejected)], ['Cancellation rate', `${found.cancellationRatePercent}%`]].map(([name, value]) => (
                  <div className="card stat" key={name}><span className="small muted">{name}</span><span className="value">{value}</span></div>
                ))}
              </div>
              <Columns title="Orders placed by day" axis={count} columns={bucketStarts(found.from, found.to, 'day').map((day) => ({ key: day, label: onDay(day), value: days.get(day) ?? 0, text: `${count(days.get(day) ?? 0)} ${days.get(day) === 1 ? 'order' : 'orders'}` }))} />
              <Table columns={['Status now', { label: 'Orders', right: true }]}>
                {Object.entries(found.byStatus).map(([status, orders]) => (
                  <tr key={status}><td>{ORDER_STATUS[status as keyof typeof ORDER_STATUS]?.[0] ?? status}</td><td className="right num">{count(orders)}</td></tr>
                ))}
              </Table>
            </>
          );
        }}
      </Load>
    </>
  );
}

function Popular({ period }: { period: Period }) {
  const popular = useQuery(report('popular', [period], () => api.admin.popularItems(period)));
  return (
    <>
      <h2>Popular items</h2>
      <Load query={popular}>
        {(items) => items.length === 0 ? <Empty title="Nothing delivered in this period" /> : (
          <Table columns={['Food item', 'Portions delivered', { label: 'Portions', right: true }, { label: 'Item revenue', right: true }]}>
            {items.map((item) => (
              <tr key={item.foodItemId}>
                <td>{item.name}</td>
                <td style={{ width: '35%' }} aria-hidden="true"><div className="bar" style={{ width: `${(item.portions / items[0].portions) * 100}%` }} /></td>
                <td className="right num">{count(item.portions)}</td>
                <td className="right num">{rupees(item.revenue)}</td>
              </tr>
            ))}
          </Table>
        )}
      </Load>
    </>
  );
}

function Payments({ period }: { period: Period }) {
  const payments = useQuery(report('payments', [period], () => api.admin.paymentReport(period)));
  return (
    <>
      <h2>Payments</h2>
      <Load query={payments}>
        {(found) => found.methods.length === 0 ? <Empty title="No payments in this period" /> : (
          <>
            <Table columns={['Method', ...['Payments', 'Collected', 'Not yet collected', 'Awaiting reconciliation'].map((name) => ({ label: name, right: true }))]}>
              {found.methods.map((m) => (
                <tr key={m.method}>
                  <td>{PAYMENT_METHOD[m.method] ?? m.method}</td>
                  {[count(m.payments), rupees(m.collected), rupees(m.notYetCollected), rupees(m.awaitingReconciliation)].map((value, i) => <td key={i} className="right num">{value}</td>)}
                </tr>
              ))}
            </Table>
            <p className="small muted">Refunded: {rupees(found.refunded)}</p>
          </>
        )}
      </Load>
    </>
  );
}

function Delivery({ period }: { period: Period }) {
  const delivery = useQuery(report('delivery', [period], () => api.admin.deliveryReport(period)));
  return (
    <>
      <h2>Delivery performance</h2>
      <Load query={delivery}>
        {(partners) => partners.length === 0 ? <Empty title="No deliveries offered in this period" /> : (
          <Table columns={['Partner', ...['Offered', 'Delivered', 'Declined', 'Failed', 'Taken back', 'Average minutes from pickup', 'Earnings'].map((name) => ({ label: name, right: true }))]}>
            {partners.map((p) => (
              <tr key={p.partnerId}>
                <td>{p.name}</td>
                {[p.offered, p.delivered, p.declined, p.failed, p.cancelled, p.averageMinutesFromPickup ?? '—', rupees(p.earnings)].map((value, i) => <td key={i} className="right num">{value}</td>)}
              </tr>
            ))}
          </Table>
        )}
      </Load>
    </>
  );
}
