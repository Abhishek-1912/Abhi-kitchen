import type { Category } from '@abhikitchen/api-client';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { ImageInput } from '../../components/ImageInput';
import { Badge, Check, Confirm, Empty, Input, Load, Modal, Notice, PageHeader, Table, useSave } from '../../components/ui';
import { api, errorMessage, fieldErrors } from '../../lib/api';

/** Screen 5. */
export function CategoriesPage() {
  const categories = useQuery({ queryKey: ['admin', 'categories'], queryFn: api.admin.categories });
  const [editing, setEditing] = useState<Category | 'new' | null>(null);
  const [removing, setRemoving] = useState<Category | null>(null);
  const remove = useSave((id: string) => api.admin.removeCategory(id), { done: 'Category deleted', after: () => setRemoving(null) });
  return (
    <>
      <PageHeader title="Categories"><button className="btn" onClick={() => setEditing('new')}>Add category</button></PageHeader>
      <Load query={categories}>
        {(list) => list.length === 0 ? <Empty title="No categories yet" message="Add one before adding food items." /> : (
          <Table columns={['', 'Name', 'Order', 'Shown', '']}>
            {list.map((c) => (
              <tr key={c.id}>
                <td>{c.imageUrl ? <img className="thumb" src={c.imageUrl} alt="" /> : null}</td>
                <td>{c.name}</td>
                <td className="num">{c.sortOrder}</td>
                <td><Badge label={c.active ? 'Shown' : 'Hidden'} tone={c.active ? 'success' : 'neutral'} /></td>
                <td>
                  <div className="row nowrap">
                    <button className="btn quiet small" onClick={() => setEditing(c)}>Edit</button>
                    <button className="btn danger small" onClick={() => { remove.reset(); setRemoving(c); }}>Delete</button>
                  </div>
                </td>
              </tr>
            ))}
          </Table>
        )}
      </Load>
      {editing ? <CategoryForm category={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} /> : null}
      {removing ? (
        <Confirm title={`Delete ${removing.name}?`} confirm="Delete" busy={remove.isPending} error={remove.error} onConfirm={() => remove.mutate(removing.id)} onClose={() => setRemoving(null)} />
      ) : null}
    </>
  );
}

function CategoryForm({ category, onClose }: { category?: Category; onClose(): void }) {
  const [name, setName] = useState(category?.name ?? '');
  const [sortOrder, setSortOrder] = useState(String(category?.sortOrder ?? 0));
  const [active, setActive] = useState(category?.active ?? true);
  const [imageUrl, setImageUrl] = useState(category?.imageUrl ?? '');
  const save = useSave(() => api.admin.saveCategory({ name: name.trim(), sortOrder: Number(sortOrder) || 0, active, imageUrl: imageUrl || undefined }, category?.id), { done: 'Category saved', after: onClose });
  const server = fieldErrors(save.error);
  return (
    <Modal title={category ? 'Edit category' : 'New category'} onClose={onClose}>
      <form className="stack" onSubmit={(e) => { e.preventDefault(); save.mutate(); }}>
        <Input label="Name" required maxLength={80} value={name} onChange={setName} error={server.name} />
        <Input label="Position in the list" type="number" value={sortOrder} onChange={setSortOrder} hint="Lower numbers come first" />
        <Check label="Shown to customers" checked={active} onChange={setActive} />
        <ImageInput label="Picture (optional)" value={imageUrl} onChange={setImageUrl} />
        {save.error ? <Notice tone="stopped">{errorMessage(save.error)}</Notice> : null}
        <div><button className="btn" disabled={!name.trim() || save.isPending}>Save</button></div>
      </form>
    </Modal>
  );
}
