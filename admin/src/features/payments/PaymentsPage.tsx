import { dateTime, rupees, type AdminPayment } from '@abhikitchen/api-client';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router';
import { Badge, Confirm, Empty, Load, PageHeader, Pager, Table, useSave } from '../../components/ui';
import { api } from '../../lib/api';
import { cashStatus, PAYMENT_METHOD } from '../../lib/labels';

/** Screen 12: payments, cash reconciliation and refunds. Online payment is switched off, so cash is what there is. */
export function PaymentsPage() {
  const [page, setPage] = useState(0);
  const payments = useQuery({ queryKey: ['admin', 'payments', page], queryFn: () => api.admin.payments(page), placeholderData: keepPreviousData });
  const [checking, setChecking] = useState<AdminPayment | null>(null);
  const reconcile = useSave((id: string) => api.admin.reconcileCash(id), { done: 'Cash reconciled', after: () => setChecking(null) });
  return (
    <>
      <PageHeader title="Payments and refunds" />
      <Load query={payments}>
        {(found) => found.items.length === 0 ? <Empty title="No payments yet" /> : (
          <>
            <Table columns={['Order', 'Customer', 'Method', { label: 'Amount', right: true }, 'State', '']}>
              {found.items.map((p) => (
                <tr key={p.id}>
                  <td><Link to={`/orders/${p.orderId}`} className="num">{p.orderNumber ?? 'View order'}</Link><div className="small muted">{dateTime(p.createdAt)}</div></td>
                  <td>{p.customer?.name ?? '—'}<div className="small muted">{p.customer?.phone}</div></td>
                  <td>{PAYMENT_METHOD[p.method] ?? p.method}</td>
                  <td className="right num">{rupees(p.amount)}</td>
                  <td>
                    {p.method === 'COD'
                      ? <Badge label={cashStatus(p.codStatus)} tone={p.codStatus === 'RECONCILED' ? 'success' : p.codStatus === 'COLLECTED' ? 'active' : 'neutral'} />
                      : <Badge label={p.status.replaceAll('_', ' ').toLowerCase()} />}
                  </td>
                  <td>{p.codStatus === 'COLLECTED' ? <button className="btn small" aria-label={`Reconcile ${p.orderNumber}`} onClick={() => { reconcile.reset(); setChecking(p); }}>Reconcile cash</button> : null}</td>
                </tr>
              ))}
            </Table>
            <Pager page={found.page} size={found.size} total={found.total} onPage={setPage} />
          </>
        )}
      </Load>
      <Refunds />
      {checking ? (
        <Confirm title={`Reconcile ${rupees(checking.amount)} for ${checking.orderNumber}?`} message="Confirm that this cash has reached the kitchen. This cannot be undone." confirm="Cash received" busy={reconcile.isPending} error={reconcile.error} onConfirm={() => reconcile.mutate(checking.id)} onClose={() => setChecking(null)} />
      ) : null}
    </>
  );
}

function Refunds() {
  const [page, setPage] = useState(0);
  const refunds = useQuery({ queryKey: ['admin', 'refunds', page], queryFn: () => api.admin.refunds(page), placeholderData: keepPreviousData });
  return (
    <>
      <h2>Refunds</h2>
      <Load query={refunds}>
        {(found) => found.items.length === 0 ? <Empty title="No refunds" message="Online payment is switched off, so there is nothing to refund through a payment provider." /> : (
          <>
            <Table columns={['Date', { label: 'Amount', right: true }, 'State', 'Reason']}>
              {found.items.map((r) => (
                <tr key={r.id}>
                  <td>{dateTime(r.createdAt)}</td>
                  <td className="right num">{rupees(r.amount)}</td>
                  <td>{r.status.replaceAll('_', ' ').toLowerCase()}</td>
                  <td>{r.reason ?? '—'}</td>
                </tr>
              ))}
            </Table>
            <Pager page={found.page} size={found.size} total={found.total} onPage={setPage} />
          </>
        )}
      </Load>
    </>
  );
}
