import { date, isZero, rupees, type Banner, type Coupon } from '@abhikitchen/api-client';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { ImageInput } from '../../components/ImageInput';
import { Badge, Check, Confirm, Empty, Input, Load, Modal, Notice, PageHeader, Select, Table, useSave } from '../../components/ui';
import { api, errorMessage, fieldErrors } from '../../lib/api';
import { fromIstInput, isAmount, toIstInput } from '../../lib/forms';

const smallestOrder = (c: Coupon) => (c.minOrderAmount && !isZero(c.minOrderAmount) ? c.minOrderAmount : null);

const discount = (c: Coupon) => (c.discountType === 'PERCENTAGE' ? `${Number(c.discountValue)}% off` : `${rupees(c.discountValue)} off`);

function state(c: Coupon): [string, 'success' | 'neutral' | 'info' | 'stopped'] {
  if (!c.active) return ['Switched off', 'neutral'];
  if (Date.parse(c.expiryDate) <= Date.now()) return ['Expired', 'stopped'];
  if (c.maxUsage != null && c.timesUsed >= c.maxUsage) return ['Used up', 'stopped'];
  if (Date.parse(c.startDate) > Date.now()) return ['Not started', 'info'];
  return ['Running', 'success'];
}

/** Screen 11: coupons (PRD 8.4) and the offer banners shown in the customer app. */
export function OffersPage() {
  return (
    <>
      <Coupons />
      <Banners />
    </>
  );
}

function Coupons() {
  const coupons = useQuery({ queryKey: ['admin', 'coupons'], queryFn: api.admin.coupons });
  const [editing, setEditing] = useState<Coupon | 'new' | null>(null);
  const toggle = useSave((c: Coupon) => api.admin.setCouponActive(c.id, !c.active), { done: 'Coupon updated', toastErrors: true });
  return (
    <>
      <PageHeader title="Coupons and offers"><button className="btn" onClick={() => setEditing('new')}>Add coupon</button></PageHeader>
      <Load query={coupons}>
        {(list) => list.length === 0 ? <Empty title="No coupons yet" /> : (
          <Table columns={['Code', 'Discount', 'Conditions', 'Runs', { label: 'Used', right: true }, 'State', '']}>
            {list.map((c) => (
              <tr key={c.id}>
                <td className="num">{c.code}</td>
                <td>{discount(c)}{c.maxDiscount ? <div className="small muted">up to {rupees(c.maxDiscount)}</div> : null}</td>
                <td className="small">
                  {smallestOrder(c) ? <div>Orders from {rupees(smallestOrder(c))}</div> : null}
                  {c.perCustomerLimit ? <div>{c.perCustomerLimit} per customer</div> : null}
                  {!smallestOrder(c) && !c.perCustomerLimit ? '—' : null}
                </td>
                <td className="small">{date(c.startDate)} to {date(c.expiryDate)}</td>
                <td className="right num">{c.timesUsed}{c.maxUsage != null ? ` / ${c.maxUsage}` : ''}</td>
                <td><Badge label={state(c)[0]} tone={state(c)[1]} /></td>
                <td>
                  <div className="row">
                    <button className="btn quiet small" aria-label={`Edit ${c.code}`} onClick={() => setEditing(c)}>Edit</button>
                    <button className="btn secondary small" disabled={toggle.isPending} onClick={() => toggle.mutate(c)}>{c.active ? 'Switch off' : 'Switch on'}</button>
                  </div>
                </td>
              </tr>
            ))}
          </Table>
        )}
      </Load>
      {editing ? <CouponForm coupon={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} /> : null}
    </>
  );
}

function CouponForm({ coupon, onClose }: { coupon?: Coupon; onClose(): void }) {
  const [draft, setDraft] = useState(() => ({
    code: coupon?.code ?? '',
    discountType: coupon?.discountType ?? ('PERCENTAGE' as Coupon['discountType']),
    discountValue: coupon?.discountValue ?? '',
    minOrderAmount: coupon?.minOrderAmount ?? '',
    maxDiscount: coupon?.maxDiscount ?? '',
    startDate: toIstInput(coupon?.startDate ?? new Date().toISOString()),
    expiryDate: toIstInput(coupon?.expiryDate ?? new Date(Date.now() + 30 * 86_400_000).toISOString()),
    maxUsage: coupon?.maxUsage?.toString() ?? '',
    perCustomerLimit: coupon?.perCustomerLimit?.toString() ?? '',
    active: coupon?.active ?? true,
  }));
  const set = <K extends keyof typeof draft>(key: K) => (value: (typeof draft)[K]) => setDraft((d) => ({ ...d, [key]: value }));
  const amountProblem = (value: string) => (value && !isAmount(value) ? 'Enter a number such as 20 or 149.50' : undefined);
  const badDates = !!draft.startDate && !!draft.expiryDate && draft.expiryDate <= draft.startDate;
  const bad = [draft.discountValue, draft.minOrderAmount, draft.maxDiscount].some(amountProblem) || badDates;
  const save = useSave(
    () => api.admin.saveCoupon({
      code: draft.code.trim(),
      discountType: draft.discountType,
      discountValue: draft.discountValue,
      minOrderAmount: draft.minOrderAmount || undefined,
      maxDiscount: draft.maxDiscount || undefined,
      startDate: fromIstInput(draft.startDate),
      expiryDate: fromIstInput(draft.expiryDate),
      maxUsage: draft.maxUsage ? Number(draft.maxUsage) : undefined,
      perCustomerLimit: draft.perCustomerLimit ? Number(draft.perCustomerLimit) : undefined,
      active: draft.active,
    }, coupon?.id),
    { done: 'Coupon saved', after: onClose },
  );
  const server = fieldErrors(save.error);
  return (
    <Modal title={coupon ? 'Edit coupon' : 'New coupon'} onClose={onClose}>
      <form className="form" onSubmit={(e) => { e.preventDefault(); if (!bad) save.mutate(); }}>
        <Input label="Code" required pattern="[A-Za-z0-9]{3,40}" title="3 to 40 letters or digits" value={draft.code} onChange={(v) => set('code')(v.toUpperCase())} error={server.code} />
        <Select label="Discount type" value={draft.discountType} onChange={(v) => set('discountType')(v as Coupon['discountType'])}>
          <option value="PERCENTAGE">Percentage</option>
          <option value="FLAT">Fixed amount in rupees</option>
        </Select>
        <Input label={draft.discountType === 'PERCENTAGE' ? 'Percent off' : 'Rupees off'} required inputMode="decimal" value={draft.discountValue} onChange={set('discountValue')} error={amountProblem(draft.discountValue) ?? server.discountValue} />
        <Input label="Largest discount in rupees (optional)" inputMode="decimal" value={draft.maxDiscount} onChange={set('maxDiscount')} error={amountProblem(draft.maxDiscount) ?? server.maxDiscount} />
        <Input label="Smallest order in rupees (optional)" inputMode="decimal" value={draft.minOrderAmount} onChange={set('minOrderAmount')} error={amountProblem(draft.minOrderAmount) ?? server.minOrderAmount} />
        <Input label="Starts (India time)" required type="datetime-local" value={draft.startDate} onChange={set('startDate')} error={server.startDate} />
        <Input label="Expires (India time)" required type="datetime-local" value={draft.expiryDate} onChange={set('expiryDate')} error={badDates ? 'Must be after the start' : server.expiryDate} />
        <Input label="Total uses allowed (optional)" type="number" min={1} value={draft.maxUsage} onChange={set('maxUsage')} error={server.maxUsage} />
        <Input label="Uses per customer (optional)" type="number" min={1} value={draft.perCustomerLimit} onChange={set('perCustomerLimit')} error={server.perCustomerLimit} />
        <Check label="Switched on" checked={draft.active} onChange={set('active')} />
        {save.error ? <div className="wide"><Notice tone="stopped">{errorMessage(save.error)}</Notice></div> : null}
        <div className="wide"><button className="btn" disabled={bad || save.isPending}>Save</button></div>
      </form>
    </Modal>
  );
}

function Banners() {
  const banners = useQuery({ queryKey: ['admin', 'banners'], queryFn: api.admin.banners });
  const [editing, setEditing] = useState<Banner | 'new' | null>(null);
  const [removing, setRemoving] = useState<Banner | null>(null);
  const remove = useSave((id: string) => api.admin.removeBanner(id), { done: 'Banner deleted', after: () => setRemoving(null) });
  return (
    <>
      <div className="row between">
        <h2>Offer banners</h2>
        <button className="btn secondary" onClick={() => setEditing('new')}>Add banner</button>
      </div>
      <Load query={banners}>
        {(list) => list.length === 0 ? <Empty title="No banners yet" message="Banners appear on the customer app’s home screen." /> : (
          <div className="cards wide">
            {list.map((b) => (
              <div className="card" key={b.id}>
                <img src={b.imageUrl} alt="" style={{ width: '100%', aspectRatio: '16 / 7', objectFit: 'cover', borderRadius: 8 }} />
                <div className="row between"><h3>{b.title}</h3><Badge label={b.active ? 'Shown' : 'Hidden'} tone={b.active ? 'success' : 'neutral'} /></div>
                <div className="row">
                  <span className="small muted">Position {b.sortOrder}</span>
                  <button className="btn quiet small" aria-label={`Edit banner ${b.title}`} onClick={() => setEditing(b)}>Edit</button>
                  <button className="btn danger small" aria-label={`Delete banner ${b.title}`} onClick={() => { remove.reset(); setRemoving(b); }}>Delete</button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Load>
      {editing ? <BannerForm banner={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} /> : null}
      {removing ? <Confirm title={`Delete the banner ${removing.title}?`} confirm="Delete" busy={remove.isPending} error={remove.error} onConfirm={() => remove.mutate(removing.id)} onClose={() => setRemoving(null)} /> : null}
    </>
  );
}

function BannerForm({ banner, onClose }: { banner?: Banner; onClose(): void }) {
  const [title, setTitle] = useState(banner?.title ?? '');
  const [imageUrl, setImageUrl] = useState(banner?.imageUrl ?? '');
  const [sortOrder, setSortOrder] = useState(String(banner?.sortOrder ?? 0));
  const [active, setActive] = useState(banner?.active ?? true);
  const save = useSave(() => api.admin.saveBanner({ title: title.trim(), imageUrl, active, sortOrder: Number(sortOrder) || 0 }, banner?.id), { done: 'Banner saved', after: onClose });
  const server = fieldErrors(save.error);
  return (
    <Modal title={banner ? 'Edit banner' : 'New banner'} onClose={onClose}>
      <form className="stack" onSubmit={(e) => { e.preventDefault(); save.mutate(); }}>
        <Input label="Title" required maxLength={120} value={title} onChange={setTitle} error={server.title} />
        <ImageInput label="Picture" value={imageUrl} onChange={setImageUrl} />
        <Input label="Position in the list" type="number" value={sortOrder} onChange={setSortOrder} hint="Lower numbers come first" />
        <Check label="Shown to customers" checked={active} onChange={setActive} />
        {save.error ? <Notice tone="stopped">{errorMessage(save.error)}</Notice> : null}
        <div><button className="btn" disabled={!title.trim() || !imageUrl || save.isPending}>Save</button></div>
      </form>
    </Modal>
  );
}
