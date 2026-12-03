import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { NavLink, Outlet } from 'react-router';
import { dateTime } from '@abhikitchen/api-client';
import { Empty, Load, Modal, useSave } from '../components/ui';
import { api, session } from '../lib/api';
import { useMe } from '../lib/me';

const ADMIN_NAV: [group: string | null, links: [to: string, label: string][]][] = [
  [null, [['/', 'Dashboard'], ['/kitchen', 'Kitchen board'], ['/orders', 'Orders']]],
  ['Menu', [['/menu/dishes', 'Food items'], ['/menu/categories', 'Categories'], ['/menu/addons', 'Add-ons']]],
  ['Delivery', [['/delivery/assignments', 'Assignments'], ['/delivery/partners', 'Partners'], ['/delivery/providers', 'Third-party']]],
  ['Business', [['/offers', 'Coupons and offers'], ['/customers', 'Customers'], ['/payments', 'Payments'], ['/reports', 'Reports'], ['/settings', 'Settings']]],
];

export function Shell() {
  const me = useMe();
  const nav = me.role === 'ADMIN' ? ADMIN_NAV : [[null, [['/kitchen', 'Kitchen board']]] as (typeof ADMIN_NAV)[number]];
  return (
    <div className="shell">
      <nav className="nav" aria-label="Main">
        <div className="brand">Abhi Kitchen</div>
        {nav.map(([group, links]) => (
          <div key={group ?? 'main'} style={{ display: 'contents' }}>
            {group ? <div className="group">{group}</div> : null}
            {links.map(([to, label]) => <NavLink key={to} to={to} end={to === '/'}>{label}</NavLink>)}
          </div>
        ))}
        <div className="who stack tight">
          <Alerts />
          <span className="small muted">{me.name} · {me.role === 'ADMIN' ? 'Admin' : 'Kitchen staff'}</span>
          <button className="btn quiet small" onClick={() => void session.end()}>Sign out</button>
        </div>
      </nav>
      <main className="content">
        <Outlet />
      </main>
    </div>
  );
}

/** What the server has raised for this account, such as an order nobody has accepted in time. */
function Alerts() {
  const [open, setOpen] = useState(false);
  const alerts = useQuery({ queryKey: ['admin', 'alerts'], queryFn: () => api.notifications.list(0, 20), refetchInterval: 30_000 });
  const read = useSave((id: string) => api.notifications.markRead(id));
  const unread = alerts.data?.items.filter((n) => !n.read).length ?? 0;
  return (
    <>
      <button className={`btn small ${unread ? '' : 'quiet'}`} onClick={() => setOpen(true)}>Alerts{unread ? ` (${unread})` : ''}</button>
      {open ? (
        <Modal title="Alerts" onClose={() => setOpen(false)}>
          <Load query={alerts}>
            {(page) => page.items.length === 0 ? <Empty title="No alerts" /> : (
              <div className="stack">
                {page.items.map((n) => (
                  <div className="card" key={n.id}>
                    <div className="row between"><h3>{n.title}</h3><span className="small muted">{dateTime(n.createdAt)}</span></div>
                    <p>{n.message}</p>
                    <div className="row">
                      {n.orderId ? <NavLink className="btn secondary small" to={`/orders/${n.orderId}`} onClick={() => setOpen(false)}>View order</NavLink> : null}
                      {n.read ? null : <button className="btn quiet small" onClick={() => read.mutate(n.id)}>Mark as read</button>}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </Load>
        </Modal>
      ) : null}
    </>
  );
}
