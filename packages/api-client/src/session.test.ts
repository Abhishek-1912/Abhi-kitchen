import { describe, expect, it } from 'vitest';
import { createApiClient, type AuthProvider } from './client';

type Call = { url: string; method: string; headers: Record<string, string>; body: string | undefined };

function server(...replies: Array<{ status: number; body?: unknown } | 'offline'>) {
  const calls: Call[] = [];
  const fetchFn = (async (url: string, init: RequestInit) => {
    calls.push({ url, method: init.method ?? 'GET', headers: init.headers as Record<string, string>, body: init.body as string | undefined });
    const reply = replies.shift();
    if (!reply || reply === 'offline') throw new TypeError('Network request failed');
    return new Response(reply.status === 204 ? null : JSON.stringify(reply.body ?? {}), { status: reply.status });
  }) as typeof fetch;
  return { calls, fetchFn };
}

function auth(refreshed: string | null): AuthProvider & { refreshes: number } {
  let token = 'old';
  return {
    refreshes: 0,
    getAccessToken: () => token,
    async refresh() {
      this.refreshes++;
      if (refreshed) token = refreshed;
      return refreshed;
    },
  };
}

describe('authenticated requests', () => {
  it('sends the access token', async () => {
    const { calls, fetchFn } = server({ status: 200, body: { items: [] } });
    await createApiClient('http://api.test', fetchFn, auth(null)).cart.get();
    expect(calls[0].headers.Authorization).toBe('Bearer old');
  });

  it('refreshes once after a 401 and repeats the request with the new token', async () => {
    const { calls, fetchFn } = server({ status: 401, body: { code: 'UNAUTHORIZED' } }, { status: 200, body: { itemCount: 2 } });
    const provider = auth('new');
    await expect(createApiClient('http://api.test', fetchFn, provider).cart.get()).resolves.toEqual({ itemCount: 2 });
    expect(provider.refreshes).toBe(1);
    expect(calls[1].headers.Authorization).toBe('Bearer new');
  });

  it('reports the 401 when the session cannot be refreshed', async () => {
    const { calls, fetchFn } = server({ status: 401, body: { code: 'UNAUTHORIZED', message: 'Please sign in' } });
    await expect(createApiClient('http://api.test', fetchFn, auth(null)).cart.get()).rejects.toMatchObject({ status: 401 });
    expect(calls).toHaveLength(1);
  });

  it('does not send a token or refresh on the sign-in calls', async () => {
    const { calls, fetchFn } = server({ status: 401, body: { code: 'BAD_CODE' } });
    const provider = auth('new');
    await expect(createApiClient('http://api.test', fetchFn, provider).auth.verifyOtp('MOBILE', '9876543210', '000000'))
      .rejects.toMatchObject({ code: 'BAD_CODE' });
    expect(calls[0].headers.Authorization).toBeUndefined();
    expect(provider.refreshes).toBe(0);
  });
});

describe('request shapes', () => {
  it('places an order with the idempotency key and a JSON body', async () => {
    const { calls, fetchFn } = server({ status: 201, body: { id: 'o1' } });
    await createApiClient('http://api.test', fetchFn).orders.place({ addressId: 'a1', paymentMethod: 'COD' }, 'key-1');
    expect(calls[0]).toMatchObject({ method: 'POST', url: 'http://api.test/api/v1/orders' });
    expect(calls[0].headers['Idempotency-Key']).toBe('key-1');
    expect(calls[0].headers['Content-Type']).toBe('application/json');
    expect(JSON.parse(calls[0].body!)).toEqual({ addressId: 'a1', paymentMethod: 'COD' });
  });

  it('leaves unset filters out of the menu query and encodes the search text', async () => {
    const { calls, fetchFn } = server({ status: 200 }, { status: 200 });
    const api = createApiClient('http://api.test', fetchFn);
    await api.menu.list({ category: 'c1', veg: undefined, page: 0 });
    await api.menu.search('paneer & rice', { veg: true });
    expect(calls[0].url).toBe('http://api.test/api/v1/food-items?category=c1&page=0');
    expect(calls[1].url).toBe('http://api.test/api/v1/food-items/search?q=paneer%20%26%20rice&veg=true');
  });

  it('accepts an empty reply', async () => {
    const { fetchFn } = server({ status: 204 });
    await expect(createApiClient('http://api.test', fetchFn).cart.clear()).resolves.toBeUndefined();
  });

  it('reports an unreachable server as a network error', async () => {
    const { fetchFn } = server('offline');
    await expect(createApiClient('http://api.test', fetchFn).menu.categories())
      .rejects.toMatchObject({ status: 0, code: 'NETWORK' });
  });
});
