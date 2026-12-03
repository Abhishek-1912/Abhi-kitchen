import { rupees, type Category, type FoodItemDetail } from '@abhikitchen/api-client';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { ImageInput } from '../../components/ImageInput';
import { Check, Confirm, Empty, Input, Load, Modal, Notice, PageHeader, Pager, Select, Table, useSave, VegMark } from '../../components/ui';
import { api, errorMessage, fieldErrors } from '../../lib/api';
import { isAmount } from '../../lib/forms';

/** Screen 6: dishes, prices, preparation times and availability (PRD 8.2). */
export function DishesPage() {
  const [page, setPage] = useState(0);
  const items = useQuery({ queryKey: ['admin', 'food-items', page], queryFn: () => api.admin.foodItems(page), placeholderData: keepPreviousData });
  const categories = useQuery({ queryKey: ['admin', 'categories'], queryFn: api.admin.categories });
  const [editing, setEditing] = useState<FoodItemDetail | 'new' | null>(null);
  const [removing, setRemoving] = useState<FoodItemDetail | null>(null);
  const available = useSave((v: { id: string; available: boolean }) => api.admin.setAvailability(v.id, v.available), { toastErrors: true });
  const remove = useSave((id: string) => api.admin.removeFoodItem(id), { done: 'Food item deleted', after: () => setRemoving(null) });
  const categoryName = (id: string) => categories.data?.find((c) => c.id === id)?.name ?? '';
  const noCategories = categories.data?.length === 0;
  return (
    <>
      <PageHeader title="Food items"><button className="btn" disabled={!categories.data?.length} onClick={() => setEditing('new')}>Add food item</button></PageHeader>
      {noCategories ? <Notice>Add a category first.</Notice> : null}
      <Load query={items}>
        {(found) => found.items.length === 0 ? <Empty title="No food items yet" /> : (
          <>
            <Table columns={['', 'Food item', 'Category', { label: 'Price', right: true }, 'Preparation', 'Add-on groups', 'Available', '']}>
              {found.items.map((detail) => {
                const { item, addonGroups } = detail;
                return (
                  <tr key={item.id}>
                    <td>{item.imageUrl ? <img className="thumb" src={item.imageUrl} alt="" /> : null}</td>
                    <td><div><VegMark veg={item.veg} /> <strong>{item.name}</strong> {item.featured ? <span className="badge info">Featured</span> : null}</div><div className="small muted">{item.description}</div></td>
                    <td>{categoryName(item.categoryId)}</td>
                    <td className="right num">{rupees(item.price)}</td>
                    <td>{item.preparationTimeMin} min</td>
                    <td className="small">{addonGroups.map((g) => g.name).join(', ') || '—'}</td>
                    <td><Check label={item.available ? 'Yes' : 'No'} checked={item.available} disabled={available.isPending} onChange={(on) => available.mutate({ id: item.id, available: on })} /></td>
                    <td>
                      <div className="row nowrap">
                        <button className="btn quiet small" aria-label={`Edit ${item.name}`} onClick={() => setEditing(detail)}>Edit</button>
                        <button className="btn danger small" aria-label={`Delete ${item.name}`} onClick={() => { remove.reset(); setRemoving(detail); }}>Delete</button>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </Table>
            <Pager page={found.page} size={found.size} total={found.total} onPage={setPage} />
          </>
        )}
      </Load>
      {editing && categories.data ? <DishForm detail={editing === 'new' ? undefined : editing} categories={categories.data} onClose={() => setEditing(null)} /> : null}
      {removing ? (
        <Confirm title={`Delete ${removing.item.name}?`} message="Customers will no longer see it. Past orders keep their record." confirm="Delete" busy={remove.isPending} error={remove.error} onConfirm={() => remove.mutate(removing.item.id)} onClose={() => setRemoving(null)} />
      ) : null}
    </>
  );
}

function DishForm({ detail, categories, onClose }: { detail?: FoodItemDetail; categories: Category[]; onClose(): void }) {
  const item = detail?.item;
  const groups = useQuery({ queryKey: ['admin', 'addons'], queryFn: api.admin.addonGroups });
  const [draft, setDraft] = useState({
    categoryId: item?.categoryId ?? categories[0]?.id ?? '',
    name: item?.name ?? '',
    description: item?.description ?? '',
    price: item?.price ?? '',
    imageUrl: item?.imageUrl ?? '',
    veg: item?.veg ?? true,
    available: item?.available ?? true,
    featured: item?.featured ?? false,
    preparationTimeMin: String(item?.preparationTimeMin ?? 20),
  });
  // The server takes the chosen add-ons; a group is on the dish when any of its add-ons is.
  const [chosen, setChosen] = useState<string[]>(detail?.addonGroups.flatMap((g) => g.addons.map((a) => a.id)) ?? []);
  const set = <K extends keyof typeof draft>(key: K) => (value: (typeof draft)[K]) => setDraft((d) => ({ ...d, [key]: value }));
  const badPrice = draft.price !== '' && !isAmount(draft.price);
  const save = useSave(
    () => api.admin.saveFoodItem({ ...draft, name: draft.name.trim(), description: draft.description.trim() || undefined, imageUrl: draft.imageUrl || undefined, preparationTimeMin: Number(draft.preparationTimeMin), addonIds: chosen }, item?.id),
    { done: 'Food item saved', after: onClose },
  );
  const server = fieldErrors(save.error);
  return (
    <Modal title={item ? 'Edit food item' : 'New food item'} onClose={onClose}>
      <form className="form" onSubmit={(e) => { e.preventDefault(); if (!badPrice) save.mutate(); }}>
        <Input label="Name" required maxLength={120} value={draft.name} onChange={set('name')} error={server.name} />
        <Select label="Category" value={draft.categoryId} onChange={set('categoryId')} error={server.categoryId}>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </Select>
        <Input label="Price in rupees" required inputMode="decimal" value={draft.price} onChange={set('price')} error={badPrice ? 'Enter an amount such as 289 or 289.50' : server.price} />
        <Input label="Preparation time in minutes" required type="number" min={1} max={600} value={draft.preparationTimeMin} onChange={set('preparationTimeMin')} error={server.preparationTimeMin} />
        <label className="field wide">Description<textarea maxLength={1000} value={draft.description} onChange={(e) => set('description')(e.target.value)} /></label>
        <Check label="Vegetarian" checked={draft.veg} onChange={set('veg')} />
        <Check label="Available to order" checked={draft.available} onChange={set('available')} />
        <Check label="Featured on the home screen" checked={draft.featured} onChange={set('featured')} />
        <div className="wide"><ImageInput label="Picture (optional)" value={draft.imageUrl} onChange={set('imageUrl')} /></div>
        <fieldset className="wide stack tight">
          <legend>Add-ons offered with this item</legend>
          {groups.data?.length === 0 ? <p className="muted small">None yet. Create them under Add-ons.</p> : null}
          {groups.data?.map((group) => (
            <div key={group.id}>
              <strong className="small">{group.name}</strong>
              <div className="row">
                {group.addons.map((addon) => (
                  <Check key={addon.id} label={`${addon.name} (+${rupees(addon.price)})${addon.active ? '' : ' · off'}`} checked={chosen.includes(addon.id)}
                    onChange={(on) => setChosen((all) => (on ? [...all, addon.id] : all.filter((id) => id !== addon.id)))} />
                ))}
              </div>
            </div>
          ))}
        </fieldset>
        {save.error ? <div className="wide"><Notice tone="stopped">{errorMessage(save.error)}</Notice></div> : null}
        <div className="wide"><button className="btn" disabled={save.isPending || !draft.name.trim() || !draft.price || badPrice}>Save</button></div>
      </form>
    </Modal>
  );
}
