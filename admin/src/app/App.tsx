import { canAccessAdminArea, type AdminArea } from '@abhikitchen/auth';
import { useQuery } from '@tanstack/react-query';
import { useEffect, useState, useSyncExternalStore, type ReactNode } from 'react';
import { Navigate, Route, Routes } from 'react-router';
import { Load } from '../components/ui';
import { LoginPage } from '../features/auth/LoginPage';
import { CustomerPage, CustomersPage } from '../features/customers/CustomersPage';
import { DashboardPage } from '../features/dashboard/DashboardPage';
import { ProvidersPage } from '../features/delivery-providers/ProvidersPage';
import { KitchenBoardPage } from '../features/kitchen/KitchenBoardPage';
import { AddonsPage } from '../features/menu/AddonsPage';
import { CategoriesPage } from '../features/menu/CategoriesPage';
import { DishesPage } from '../features/menu/DishesPage';
import { OffersPage } from '../features/offers/OffersPage';
import { OrderPage } from '../features/orders/OrderPage';
import { OrdersPage } from '../features/orders/OrdersPage';
import { AssignmentsPage } from '../features/partners/AssignmentsPage';
import { PartnersPage } from '../features/partners/PartnersPage';
import { PaymentsPage } from '../features/payments/PaymentsPage';
import { ReportsPage } from '../features/reports/ReportsPage';
import { SettingsPage } from '../features/settings/SettingsPage';
import { api, queryClient, session } from '../lib/api';
import { MeContext, useMe } from '../lib/me';
import { Shell } from './Shell';

export function App() {
  const status = useSyncExternalStore(session.subscribe, session.status);
  useEffect(() => {
    void session.restore();
  }, []);
  // Whatever was read for one account must not be shown to the next.
  useEffect(() => {
    if (status === 'signedOut') queryClient.clear();
  }, [status]);

  if (status === 'restoring') return <main className="centered"><p className="muted" role="status">Opening…</p></main>;
  if (status === 'unreachable') {
    return (
      <main className="centered stack">
        <p role="alert">Cannot reach the server.</p>
        <button className="btn" onClick={() => void session.restore()}>Try again</button>
      </main>
    );
  }
  return <SignedIn signedIn={status === 'signedIn'} />;
}

function SignedIn({ signedIn }: { signedIn: boolean }) {
  const [refused, setRefused] = useState<string>();
  const me = useQuery({ queryKey: ['me'], queryFn: api.auth.me, enabled: signedIn });
  const wrongAccount = !!me.data && me.data.role !== 'ADMIN' && me.data.role !== 'KITCHEN_STAFF';
  useEffect(() => {
    if (!wrongAccount) return;
    setRefused('This account cannot use the dashboard.');
    void session.end();
  }, [wrongAccount]);

  if (!signedIn) return <LoginPage notice={refused} onSignedIn={(account) => { setRefused(undefined); queryClient.setQueryData(['me'], account); }} />;
  return (
    <main style={{ display: 'contents' }}>
      <Load query={me}>
        {(account) => wrongAccount ? null : (
          <MeContext.Provider value={account}>
            <Screens />
          </MeContext.Provider>
        )}
      </Load>
    </main>
  );
}

/** Kitchen staff see the kitchen board and order detail only (PRD 4.3). The server refuses the rest. */
function Allowed({ area, children }: { area: AdminArea; children: ReactNode }) {
  return canAccessAdminArea(useMe().role, area) ? children : <Navigate to="/kitchen" replace />;
}

function Screens() {
  const manage = (page: ReactNode) => <Allowed area="management">{page}</Allowed>;
  return (
    <Routes>
      <Route element={<Shell />}>
        <Route index element={manage(<DashboardPage />)} />
        <Route path="kitchen" element={<KitchenBoardPage />} />
        <Route path="orders" element={manage(<OrdersPage />)} />
        <Route path="orders/:id" element={<OrderPage />} />
        <Route path="menu/dishes" element={manage(<DishesPage />)} />
        <Route path="menu/categories" element={manage(<CategoriesPage />)} />
        <Route path="menu/addons" element={manage(<AddonsPage />)} />
        <Route path="delivery/assignments" element={manage(<AssignmentsPage />)} />
        <Route path="delivery/partners" element={manage(<PartnersPage />)} />
        <Route path="delivery/providers" element={manage(<ProvidersPage />)} />
        <Route path="offers" element={manage(<OffersPage />)} />
        <Route path="customers" element={manage(<CustomersPage />)} />
        <Route path="customers/:id" element={manage(<CustomerPage />)} />
        <Route path="payments" element={manage(<PaymentsPage />)} />
        <Route path="reports" element={manage(<ReportsPage />)} />
        <Route path="settings" element={manage(<SettingsPage />)} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
