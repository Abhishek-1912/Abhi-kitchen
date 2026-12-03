import { dateTime, rupees, type DeliveryPartner } from '@abhikitchen/api-client';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router';
import { Badge, Confirm, Empty, Input, Load, Modal, Notice, PageHeader, Pager, Table, useSave } from '../../components/ui';
import { api, errorMessage, fieldErrors } from '../../lib/api';
import { DELIVERY_STATUS } from '../../lib/labels';

const APPROVAL = { PENDING: ['Waiting for approval', 'active'], APPROVED: ['Approved', 'success'], DECLINED: ['Declined', 'stopped'] } as const;

/** Screen 8: the kitchen's own partners are created, approved and deactivated here (PRD 8.6). */
export function PartnersPage() {
  const [page, setPage] = useState(0);
  const partners = useQuery({ queryKey: ['admin', 'partners', page], queryFn: () => api.admin.partners(page), placeholderData: keepPreviousData, refetchInterval: 15_000 });
  const [adding, setAdding] = useState(false);
  const [history, setHistory] = useState<DeliveryPartner | null>(null);
  const [changing, setChanging] = useState<{ partner: DeliveryPartner; to: 'decline' | 'deactivate' } | null>(null);
  const decide = useSave((v: { id: string; decision: 'APPROVED' | 'DECLINED' }) => api.admin.decidePartner(v.id, v.decision), { done: 'Partner updated', after: () => setChanging(null), toastErrors: true });
  const activate = useSave((v: { id: string; active: boolean }) => api.admin.setPartnerActive(v.id, v.active), { done: 'Partner updated', after: () => setChanging(null), toastErrors: true });
  return (
    <>
      <PageHeader title="Delivery partners"><button className="btn" onClick={() => setAdding(true)}>Add partner</button></PageHeader>
      <Load query={partners}>
        {(found) => found.items.length === 0 ? <Empty title="No delivery partners yet" /> : (
          <>
            <Table columns={['Partner', 'Vehicle', 'Approval', 'Account', 'Right now', '']}>
              {found.items.map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.name}</strong><div className="small muted">{p.phone}{p.email ? ` · ${p.email}` : ''}</div></td>
                  <td>{p.vehicleType}<div className="small muted">{p.vehicleNumber}</div></td>
                  <td><Badge label={APPROVAL[p.approvalStatus][0]} tone={APPROVAL[p.approvalStatus][1]} /></td>
                  <td><Badge label={p.active ? 'Active' : 'Deactivated'} tone={p.active ? 'success' : 'neutral'} /></td>
                  <td>{p.onDelivery ? <Badge label="On a delivery" tone="info" /> : <Badge label={p.availability === 'ONLINE' ? 'Online' : 'Offline'} tone={p.availability === 'ONLINE' ? 'success' : 'neutral'} />}</td>
                  <td>
                    <div className="row">
                      {p.approvalStatus !== 'APPROVED' ? <button className="btn small" disabled={decide.isPending} onClick={() => decide.mutate({ id: p.id, decision: 'APPROVED' })}>Approve</button> : null}
                      {p.approvalStatus !== 'DECLINED' ? <button className="btn danger small" onClick={() => { decide.reset(); setChanging({ partner: p, to: 'decline' }); }}>Decline</button> : null}
                      {p.active
                        ? <button className="btn danger small" onClick={() => { activate.reset(); setChanging({ partner: p, to: 'deactivate' }); }}>Deactivate</button>
                        : <button className="btn secondary small" disabled={activate.isPending} onClick={() => activate.mutate({ id: p.id, active: true })}>Activate</button>}
                      <button className="btn quiet small" onClick={() => setHistory(p)}>History</button>
                    </div>
                  </td>
                </tr>
              ))}
            </Table>
            <Pager page={found.page} size={found.size} total={found.total} onPage={setPage} />
          </>
        )}
      </Load>
      {adding ? <PartnerForm onClose={() => setAdding(false)} /> : null}
      {history ? <History partner={history} onClose={() => setHistory(null)} /> : null}
      {changing ? (
        <Confirm
          title={`${changing.to === 'decline' ? 'Decline' : 'Deactivate'} ${changing.partner.name}?`}
          message="They will be taken offline and cannot receive deliveries."
          confirm={changing.to === 'decline' ? 'Decline' : 'Deactivate'}
          busy={decide.isPending || activate.isPending}
          error={changing.to === 'decline' ? decide.error : activate.error}
          onConfirm={() => changing.to === 'decline' ? decide.mutate({ id: changing.partner.id, decision: 'DECLINED' }) : activate.mutate({ id: changing.partner.id, active: false })}
          onClose={() => setChanging(null)}
        />
      ) : null}
    </>
  );
}

function PartnerForm({ onClose }: { onClose(): void }) {
  const [draft, setDraft] = useState({ name: '', phone: '', email: '', vehicleType: '', vehicleNumber: '' });
  const set = (key: keyof typeof draft) => (value: string) => setDraft((d) => ({ ...d, [key]: value }));
  const save = useSave(
    () => api.admin.createPartner({ name: draft.name.trim(), phone: draft.phone.trim(), email: draft.email.trim() || undefined, vehicleType: draft.vehicleType.trim(), vehicleNumber: draft.vehicleNumber.trim() || undefined }),
    { done: 'Partner added. Approve them to let them take deliveries.', after: onClose },
  );
  const server = fieldErrors(save.error);
  return (
    <Modal title="New delivery partner" onClose={onClose}>
      <form className="form" onSubmit={(e) => { e.preventDefault(); save.mutate(); }}>
        <Input label="Name" required maxLength={120} value={draft.name} onChange={set('name')} error={server.name} />
        <Input label="Mobile number" required inputMode="tel" value={draft.phone} onChange={set('phone')} error={server.phone} hint="The partner signs in with this" />
        <Input label="Email (optional)" type="email" maxLength={254} value={draft.email} onChange={set('email')} error={server.email} />
        <Input label="Vehicle type" required maxLength={30} value={draft.vehicleType} onChange={set('vehicleType')} error={server.vehicleType} />
        <Input label="Vehicle number (optional)" maxLength={20} value={draft.vehicleNumber} onChange={set('vehicleNumber')} error={server.vehicleNumber} />
        {save.error ? <div className="wide"><Notice tone="stopped">{errorMessage(save.error)}</Notice></div> : null}
        <div className="wide"><button className="btn" disabled={save.isPending}>Add partner</button></div>
      </form>
    </Modal>
  );
}

function History({ partner, onClose }: { partner: DeliveryPartner; onClose(): void }) {
  const [page, setPage] = useState(0);
  const deliveries = useQuery({ queryKey: ['admin', 'partner-deliveries', partner.id, page], queryFn: () => api.admin.partnerDeliveries(partner.id, page), placeholderData: keepPreviousData });
  return (
    <Modal title={`Deliveries by ${partner.name}`} onClose={onClose}>
      <Load query={deliveries}>
        {(found) => found.items.length === 0 ? <Empty title="No deliveries yet" /> : (
          <>
            <Table columns={['Order', 'Assigned', 'Outcome', { label: 'Earning', right: true }]}>
              {found.items.map((a) => (
                <tr key={a.id}>
                  <td><Link to={`/orders/${a.orderId}`} className="num">{a.orderNumber}</Link></td>
                  <td>{dateTime(a.assignedAt)}</td>
                  <td><Badge label={DELIVERY_STATUS[a.status][0]} tone={DELIVERY_STATUS[a.status][1]} /><div className="small muted">{a.rejectReason}</div></td>
                  <td className="right num">{rupees(a.earning)}</td>
                </tr>
              ))}
            </Table>
            <Pager page={found.page} size={found.size} total={found.total} onPage={setPage} />
          </>
        )}
      </Load>
    </Modal>
  );
}
