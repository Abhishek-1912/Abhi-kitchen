import type { OrderStatus } from '@abhikitchen/api-client';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useSearchParams } from 'react-router';
import { Empty, Input, Load, PageHeader, Pager, Select } from '../../components/ui';
import { api } from '../../lib/api';
import { ORDER_STATUS } from '../../lib/labels';
import { useLiveOrders } from '../../lib/live';
import { OrderTable } from './OrderTable';

/** Screen 3: all orders, filtered by status and day (PRD 8.3). The filters live in the address, so back works. */
export function OrdersPage() {
  const [params, setParams] = useSearchParams();
  const status = (params.get('status') ?? '') as OrderStatus | '';
  const from = params.get('from') ?? '';
  const to = params.get('to') ?? '';
  const page = Number(params.get('page') ?? 0);
  const live = useLiveOrders();
  const orders = useQuery({
    queryKey: ['admin', 'orders', status, from, to, page],
    queryFn: () => api.admin.orders({ status: status || undefined, from: from || undefined, to: to || undefined, page }),
    placeholderData: keepPreviousData,
    refetchInterval: live ? 60_000 : 15_000,
  });
  const set = (key: string) => (value: string) =>
    setParams((old) => {
      const next = new URLSearchParams(old);
      value ? next.set(key, value) : next.delete(key);
      if (key !== 'page') next.delete('page');
      return next;
    });
  return (
    <>
      <PageHeader title="Orders" subtitle={live ? 'Updating live' : 'Checking every few seconds'} />
      <div className="form">
        <Select label="Status" value={status} onChange={set('status')}>
          <option value="">All</option>
          {Object.entries(ORDER_STATUS).map(([value, [label]]) => <option key={value} value={value}>{label}</option>)}
        </Select>
        <Input label="From" type="date" value={from} onChange={set('from')} />
        <Input label="To" type="date" value={to} onChange={set('to')} />
      </div>
      <Load query={orders}>
        {(found) => found.items.length === 0 ? <Empty title="No orders match" /> : (
          <>
            <OrderTable orders={found.items} />
            <Pager page={found.page} size={found.size} total={found.total} onPage={(p) => set('page')(p ? String(p) : '')} />
          </>
        )}
      </Load>
    </>
  );
}
