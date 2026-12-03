import { dateTime, rupees, type Customer } from '@abhikitchen/api-client';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { Badge, Empty, Input, Load, PageHeader, Pager, Table } from '../../components/ui';
import { api } from '../../lib/api';
import { StatusBadge } from '../orders/OrderParts';

function Contact({ customer }: { customer: Customer }) {
  return (
    <div>
      <div>{customer.phone ? `${customer.phone}${customer.phoneVerified ? '' : ' (not verified)'}` : null}</div>
      <div className="small muted">{customer.email ? `${customer.email}${customer.emailVerified ? '' : ' (not verified)'}` : null}</div>
    </div>
  );
}

/** Screen 7. The admin can look customers up; nothing about them is changed here. */
export function CustomersPage() {
  const [typed, setTyped] = useState('');
  const [search, setSearch] = useState({ q: '', page: 0 });
  const customers = useQuery({ queryKey: ['admin', 'customers', search], queryFn: () => api.admin.customers(search.q, search.page), placeholderData: keepPreviousData });
  return (
    <>
      <PageHeader title="Customers" />
      <form className="row" role="search" onSubmit={(e) => { e.preventDefault(); setSearch({ q: typed.trim(), page: 0 }); }}>
        <Input label="Name, phone or email" type="search" value={typed} onChange={setTyped} />
        <button className="btn secondary">Search</button>
      </form>
      <Load query={customers}>
        {(found) => found.items.length === 0 ? <Empty title={search.q ? 'No customer matches' : 'No customers yet'} /> : (
          <>
            <Table columns={['Name', 'Contact', 'Account']}>
              {found.items.map((c) => (
                <tr key={c.id}>
                  <td><Link to={`/customers/${c.id}`}>{c.name || 'No name yet'}</Link></td>
                  <td><Contact customer={c} /></td>
                  <td><Badge label={c.active ? 'Active' : 'Closed'} tone={c.active ? 'success' : 'neutral'} /></td>
                </tr>
              ))}
            </Table>
            <Pager page={found.page} size={found.size} total={found.total} onPage={(page) => setSearch((s) => ({ ...s, page }))} />
          </>
        )}
      </Load>
    </>
  );
}

export function CustomerPage() {
  const { id = '' } = useParams();
  const [page, setPage] = useState(0);
  const detail = useQuery({ queryKey: ['admin', 'customer', id, page], queryFn: () => api.admin.customer(id, page), placeholderData: keepPreviousData });
  return (
    <>
      <Link to="/customers">‹ All customers</Link>
      <Load query={detail}>
        {({ customer, orders }) => (
          <>
            <PageHeader title={customer.name || 'No name yet'} />
            <div className="card"><Contact customer={customer} /></div>
            <h2>Orders</h2>
            {orders.items.length === 0 ? <Empty title="No orders yet" /> : (
              <>
                <Table columns={['Order', 'Items', { label: 'Total', right: true }, 'Status']}>
                  {orders.items.map((o) => (
                    <tr key={o.id}>
                      <td><Link to={`/orders/${o.id}`} className="num">{o.orderNumber}</Link><div className="small muted">{dateTime(o.placedAt)}</div></td>
                      <td>{o.items.join(', ')}</td>
                      <td className="right num">{rupees(o.total)}</td>
                      <td><StatusBadge status={o.status} /></td>
                    </tr>
                  ))}
                </Table>
                <Pager page={orders.page} size={orders.size} total={orders.total} onPage={setPage} />
              </>
            )}
          </>
        )}
      </Load>
    </>
  );
}
