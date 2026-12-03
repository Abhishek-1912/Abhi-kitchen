import { rupees, type Addon, type AddonGroup } from '@abhikitchen/api-client';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Badge, Check, Empty, Input, Load, Modal, Notice, PageHeader, useSave } from '../../components/ui';
import { api, errorMessage, fieldErrors } from '../../lib/api';
import { isAmount } from '../../lib/forms';

/** Add-ons and their groups (PRD 8.2). They are switched off rather than deleted, as past orders name them. */
export function AddonsPage() {
  const groups = useQuery({ queryKey: ['admin', 'addons'], queryFn: api.admin.addonGroups });
  const [group, setGroup] = useState<AddonGroup | 'new' | null>(null);
  const [addon, setAddon] = useState<{ group: AddonGroup; addon?: Addon } | null>(null);
  return (
    <>
      <PageHeader title="Add-ons" subtitle="Choose which of these each food item offers under Food items."><button className="btn" onClick={() => setGroup('new')}>Add group</button></PageHeader>
      <Load query={groups}>
        {(list) => list.length === 0 ? <Empty title="No add-on groups yet" message="A group holds choices such as breads or extra toppings." /> : (
          <div className="cards">
            {list.map((g) => (
              <section className="card stack" key={g.id}>
                <div className="row between">
                  <div><h2>{g.name}</h2><span className="small muted">Customer chooses {g.minSelect} to {g.maxSelect}</span></div>
                  <button className="btn quiet small" aria-label={`Edit group ${g.name}`} onClick={() => setGroup(g)}>Edit group</button>
                </div>
                {g.addons.map((a) => (
                  <div className="row between" key={a.id}>
                    <span>{a.name} · <span className="num">{rupees(a.price)}</span></span>
                    <span className="row">
                      {a.active ? null : <Badge label="Off" />}
                      <button className="btn quiet small" aria-label={`Edit ${a.name}`} onClick={() => setAddon({ group: g, addon: a })}>Edit</button>
                    </span>
                  </div>
                ))}
                <div><button className="btn secondary small" onClick={() => setAddon({ group: g })}>Add add-on</button></div>
              </section>
            ))}
          </div>
        )}
      </Load>
      {group ? <GroupForm group={group === 'new' ? undefined : group} onClose={() => setGroup(null)} /> : null}
      {addon ? <AddonForm {...addon} onClose={() => setAddon(null)} /> : null}
    </>
  );
}

function GroupForm({ group, onClose }: { group?: AddonGroup; onClose(): void }) {
  const [name, setName] = useState(group?.name ?? '');
  const [min, setMin] = useState(String(group?.minSelect ?? 0));
  const [max, setMax] = useState(String(group?.maxSelect ?? 1));
  const badRange = Number(max) < Number(min);
  const save = useSave(() => api.admin.saveAddonGroup({ name: name.trim(), minSelect: Number(min), maxSelect: Number(max) }, group?.id), { done: 'Group saved', after: onClose });
  const server = fieldErrors(save.error);
  return (
    <Modal title={group ? 'Edit group' : 'New group'} onClose={onClose}>
      <form className="stack" onSubmit={(e) => { e.preventDefault(); if (!badRange) save.mutate(); }}>
        <Input label="Name" required maxLength={80} value={name} onChange={setName} error={server.name} />
        <Input label="Fewest the customer must choose" required type="number" min={0} max={20} value={min} onChange={setMin} error={server.minSelect} />
        <Input label="Most the customer may choose" required type="number" min={1} max={20} value={max} onChange={setMax} error={badRange ? 'Cannot be below the fewest' : server.maxSelect} />
        {save.error ? <Notice tone="stopped">{errorMessage(save.error)}</Notice> : null}
        <div><button className="btn" disabled={!name.trim() || badRange || save.isPending}>Save</button></div>
      </form>
    </Modal>
  );
}

function AddonForm({ group, addon, onClose }: { group: AddonGroup; addon?: Addon; onClose(): void }) {
  const [name, setName] = useState(addon?.name ?? '');
  const [price, setPrice] = useState(addon?.price ?? '');
  const [active, setActive] = useState(addon?.active ?? true);
  const badPrice = price !== '' && !isAmount(price);
  const save = useSave(() => api.admin.saveAddon({ groupId: group.id, name: name.trim(), price, active }, addon?.id), { done: 'Add-on saved', after: onClose });
  const server = fieldErrors(save.error);
  return (
    <Modal title={`${addon ? 'Edit' : 'New'} add-on in ${group.name}`} onClose={onClose}>
      <form className="stack" onSubmit={(e) => { e.preventDefault(); if (!badPrice) save.mutate(); }}>
        <Input label="Name" required maxLength={80} value={name} onChange={setName} error={server.name} />
        <Input label="Extra price in rupees" required inputMode="decimal" value={price} onChange={setPrice} error={badPrice ? 'Enter an amount such as 0 or 45' : server.price} />
        <Check label="Offered to customers" checked={active} onChange={setActive} />
        {save.error ? <Notice tone="stopped">{errorMessage(save.error)}</Notice> : null}
        <div><button className="btn" disabled={!name.trim() || !price || badPrice || save.isPending}>Save</button></div>
      </form>
    </Modal>
  );
}
