import { ApiError, type KitchenSettings, type StaffMember } from '@abhikitchen/api-client';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Check, Empty, Input, Load, Modal, Notice, PageHeader, Table, useSave } from '../../components/ui';
import { api, errorMessage, fieldErrors } from '../../lib/api';
import { toSettings, toSettingsDraft } from '../../lib/settings';

/** Screen 14: the kitchen's own settings (PRD 16.1) and its staff accounts (PRD 8.6). */
export function SettingsPage() {
  // A kitchen that has never saved settings has none to read, and starts from an empty form.
  const settings = useQuery({
    queryKey: ['admin', 'settings'],
    queryFn: () => api.admin.settings().catch((error: unknown) => {
      if (error instanceof ApiError && error.code === 'SETTINGS_NOT_CONFIGURED') return null;
      throw error;
    }),
    // A refetch must not overwrite what is being typed.
    refetchOnWindowFocus: false,
  });
  return (
    <>
      <PageHeader title="Business settings" />
      <Load query={settings}>{(saved) => <SettingsForm saved={saved} />}</Load>
      <Staff />
    </>
  );
}

function SettingsForm({ saved }: { saved: KitchenSettings | null }) {
  const [draft, setDraft] = useState(() => toSettingsDraft(saved));
  const set = <K extends keyof typeof draft>(key: K) => (value: (typeof draft)[K]) => setDraft((d) => ({ ...d, [key]: value }));
  const save = useSave(() => api.admin.saveSettings(toSettings(draft)), { done: 'Settings saved', after: (now) => setDraft(toSettingsDraft(now)) });
  const server = fieldErrors(save.error);
  const field = (key: Exclude<keyof typeof draft, 'temporarilyClosed'>, label: string, extra: Partial<Parameters<typeof Input>[0]> = {}) => (
    <Input label={label} required inputMode="decimal" {...extra} value={draft[key]} onChange={set(key)} error={server[key]} />
  );
  return (
    <form className="card" onSubmit={(e) => { e.preventDefault(); save.mutate(); }}>
      {saved ? null : <Notice>The kitchen has no settings yet. Customers cannot order until these are saved.</Notice>}
      <div className="form">
        <div className="wide"><Check label="Temporarily closed (no new orders)" checked={draft.temporarilyClosed} onChange={set('temporarilyClosed')} /></div>
        {field('openingTime', 'Opens (India time)', { type: 'time', inputMode: undefined })}
        {field('closingTime', 'Closes (India time)', { type: 'time', inputMode: undefined })}
        {field('kitchenLatitude', 'Kitchen latitude')}
        {field('kitchenLongitude', 'Kitchen longitude')}
        {field('serviceRadiusKm', 'Delivery radius in km', { hint: '0.1 to 100' })}
        {field('avgPrepTimeMin', 'Average preparation time in minutes', { type: 'number', min: 1, max: 600 })}
        {field('minOrderValue', 'Smallest order in rupees')}
        {field('deliveryCharge', 'Delivery charge in rupees')}
        {field('freeDeliveryThreshold', 'Free delivery from, in rupees (optional)', { required: false })}
        {field('taxRate', 'Tax rate in percent')}
        {field('supportPhone', 'Support phone (optional)', { required: false, inputMode: 'tel', maxLength: 20 })}
        {field('supportEmail', 'Support email (optional)', { required: false, inputMode: 'email', type: 'email' })}
      </div>
      {save.error ? <Notice tone="stopped">{errorMessage(save.error)}</Notice> : null}
      <div><button className="btn" disabled={save.isPending}>Save settings</button></div>
    </form>
  );
}

function Staff() {
  const staff = useQuery({ queryKey: ['admin', 'staff'], queryFn: api.admin.staff });
  const [adding, setAdding] = useState(false);
  const change = useSave((s: StaffMember) => api.admin.updateStaff(s.id, { active: s.active, canAcceptRejectOrders: s.canAcceptRejectOrders }), { done: 'Staff member updated', toastErrors: true });
  return (
    <>
      <div className="row between">
        <h2>Kitchen staff</h2>
        <button className="btn secondary" onClick={() => setAdding(true)}>Add staff member</button>
      </div>
      <Load query={staff}>
        {(list) => list.length === 0 ? <Empty title="No kitchen staff yet" /> : (
          <Table columns={['Name', 'Contact', 'May accept and reject orders', 'Can sign in']}>
            {list.map((s) => (
              <tr key={s.id}>
                <td>{s.name}</td>
                <td>{s.email}<div className="small muted">{s.phone}</div></td>
                <td><Check label={s.canAcceptRejectOrders ? 'Yes' : 'No'} disabled={change.isPending} checked={s.canAcceptRejectOrders} onChange={(on) => change.mutate({ ...s, canAcceptRejectOrders: on })} /></td>
                <td><Check label={s.active ? 'Yes' : 'No'} disabled={change.isPending} checked={s.active} onChange={(on) => change.mutate({ ...s, active: on })} /></td>
              </tr>
            ))}
          </Table>
        )}
      </Load>
      {adding ? <StaffForm onClose={() => setAdding(false)} /> : null}
    </>
  );
}

function StaffForm({ onClose }: { onClose(): void }) {
  const [draft, setDraft] = useState({ name: '', phone: '', email: '', password: '', canAcceptRejectOrders: false });
  const set = <K extends keyof typeof draft>(key: K) => (value: (typeof draft)[K]) => setDraft((d) => ({ ...d, [key]: value }));
  const save = useSave(() => api.admin.createStaff(draft), { done: 'Staff member added', after: onClose });
  const server = fieldErrors(save.error);
  return (
    <Modal title="New staff member" onClose={onClose}>
      <form className="form" onSubmit={(e) => { e.preventDefault(); save.mutate(); }}>
        <Input label="Name" required maxLength={120} value={draft.name} onChange={set('name')} error={server.name} />
        <Input label="Mobile number" required inputMode="tel" maxLength={20} value={draft.phone} onChange={set('phone')} error={server.phone} />
        <Input label="Email" required type="email" maxLength={254} value={draft.email} onChange={set('email')} error={server.email} />
        <Input label="Password" required type="password" autoComplete="new-password" minLength={12} maxLength={72} value={draft.password} onChange={set('password')} error={server.password} hint="At least 12 characters. Pass it to them privately." />
        <Check label="May accept and reject orders" checked={draft.canAcceptRejectOrders} onChange={set('canAcceptRejectOrders')} />
        {save.error ? <div className="wide"><Notice tone="stopped">{errorMessage(save.error)}</Notice></div> : null}
        <div className="wide"><button className="btn" disabled={save.isPending}>Add staff member</button></div>
      </form>
    </Modal>
  );
}
