import { createApiClient, useHealth } from '@abhikitchen/api-client';

const api = createApiClient(import.meta.env.VITE_API_URL ?? 'http://localhost:8095');

/** Setup placeholder shown until the real screens are built. */
export function SetupStatus() {
  const health = useHealth(api);
  const state = health.isPending ? 'checking' : health.data?.status === 'UP' ? 'connected' : 'offline';
  return (
    <main>
      <h1>Abhi Kitchen Admin</h1>
      <p className={state} role="status">
        {state === 'checking' ? 'Checking the server…' : state === 'connected' ? 'Connected to the server' : 'Cannot reach the server'}
      </p>
    </main>
  );
}
