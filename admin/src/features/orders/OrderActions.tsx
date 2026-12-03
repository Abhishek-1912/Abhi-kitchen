import { rupees, type StaffOrder } from '@abhikitchen/api-client';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Confirm, Input, Load, Modal, Notice, Select, useSave } from '../../components/ui';
import { api, errorMessage } from '../../lib/api';
import { isAmount } from '../../lib/forms';
import { useMe } from '../../lib/me';
import { orderActions, type OrderAction } from '../../lib/orderActions';

const MOVES = { accept: ['Accept', 'ACCEPTED'], prepare: ['Start preparing', 'PREPARING'], ready: ['Mark ready', 'READY_FOR_PICKUP'] } as const;

const REASONED = {
  reject: { button: 'Reject', title: 'Reject this order?', reason: 'Reason, shown to the customer' },
  cancel: { button: 'Cancel order', title: 'Cancel this order?', reason: 'Reason, shown to the customer' },
  cancelDelivery: { button: 'Take delivery back', title: 'Take the delivery back from this partner?', reason: 'Reason, kept on the assignment' },
  deliveryFailed: { button: 'Could not deliver', title: 'End this order as undeliverable?', reason: 'Reason, shown to the customer' },
} as const;

type Reasoned = keyof typeof REASONED;

export function OrderActions({ order }: { order: StaffOrder }) {
  const me = useMe();
  const [asking, setAsking] = useState<Reasoned | 'assign' | null>(null);
  const move = useSave((to: StaffOrder['status']) => api.admin.setOrderStatus(order.id, to), { done: `${order.orderNumber} updated`, toastErrors: true });
  const explain = useSave(
    ({ kind, reason }: { kind: Reasoned; reason: string }): Promise<unknown> =>
      kind === 'reject' ? api.admin.setOrderStatus(order.id, 'REJECTED', reason)
        : kind === 'cancel' ? api.admin.cancelOrder(order.id, reason)
          : kind === 'cancelDelivery' ? api.admin.cancelDelivery(order.id, reason)
            : api.admin.deliveryFailed(order.id, reason),
    { done: `${order.orderNumber} updated`, after: () => setAsking(null) },
  );
  const actions = orderActions(order, me);
  if (!actions.length) return null;

  const button = (action: OrderAction) => {
    if (action in MOVES) {
      const [label, to] = MOVES[action as keyof typeof MOVES];
      return <button key={action} className="btn small" disabled={move.isPending} onClick={() => move.mutate(to)}>{label}</button>;
    }
    if (action === 'assign') return <button key={action} className="btn small" onClick={() => setAsking('assign')}>Assign partner</button>;
    const kind = action as Reasoned;
    return <button key={action} className="btn danger small" onClick={() => { explain.reset(); setAsking(kind); }}>{REASONED[kind].button}</button>;
  };

  return (
    <div className="row">
      {actions.map(button)}
      {asking === 'assign' ? <AssignDialog order={order} onClose={() => setAsking(null)} /> : null}
      {asking && asking !== 'assign' ? (
        <Confirm
          title={`${REASONED[asking].title} (${order.orderNumber})`}
          message={asking === 'deliveryFailed' ? 'The order is cancelled and the partner is freed. Cash already recorded as collected stays recorded.' : undefined}
          confirm={REASONED[asking].button}
          reasonLabel={REASONED[asking].reason}
          busy={explain.isPending}
          error={explain.error}
          onConfirm={(reason) => explain.mutate({ kind: asking, reason })}
          onClose={() => setAsking(null)}
        />
      ) : null}
    </div>
  );
}

/** Manual assignment of one of the kitchen's own partners (PRD 6.3). */
function AssignDialog({ order, onClose }: { order: StaffOrder; onClose(): void }) {
  const partners = useQuery({ queryKey: ['admin', 'partners', 'all'], queryFn: () => api.admin.partners(0, 100), refetchInterval: 10_000 });
  const [partnerId, setPartnerId] = useState('');
  const [earning, setEarning] = useState('');
  const bad = earning !== '' && !isAmount(earning);
  const assign = useSave(() => api.admin.assignDelivery(order.id, partnerId, earning || undefined), { done: `Delivery request sent for ${order.orderNumber}`, after: onClose });
  return (
    <Modal title={`Assign ${order.orderNumber}`} onClose={onClose}>
      <Load query={partners}>
        {(page) => {
          const free = page.items.filter((p) => p.approvalStatus === 'APPROVED' && p.active && p.availability === 'ONLINE' && !p.onDelivery);
          return free.length === 0 ? (
            <p>No partner is free. A partner must be approved, active, online and not on another delivery.</p>
          ) : (
            <form className="stack" onSubmit={(e) => { e.preventDefault(); if (partnerId && !bad) assign.mutate(); }}>
              <Select label="Delivery partner" value={partnerId} onChange={setPartnerId}>
                <option value="">Choose a partner</option>
                {free.map((p) => <option key={p.id} value={p.id}>{p.name} · {p.vehicleType}</option>)}
              </Select>
              <Input label="Partner’s earning in rupees (optional)" inputMode="decimal" value={earning} onChange={setEarning} error={bad ? 'Enter an amount such as 40 or 40.50' : undefined} />
              {order.total ? <p className="muted small">Order total {rupees(order.total)}</p> : null}
              {assign.error ? <Notice tone="stopped">{errorMessage(assign.error)}</Notice> : null}
              <div><button className="btn" disabled={!partnerId || bad || assign.isPending}>Send request</button></div>
            </form>
          );
        }}
      </Load>
    </Modal>
  );
}
