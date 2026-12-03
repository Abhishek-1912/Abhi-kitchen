import { describe, expect, it } from 'vitest';
import { createSession, type SessionBackend, type TokenStore } from './index';

function memory(initial: string | null = null): TokenStore & { value: string | null } {
  return {
    value: initial,
    async getRefreshToken() { return this.value; },
    async setRefreshToken(token) { this.value = token; },
    async clear() { this.value = null; },
  };
}

class Refused extends Error {}

function backend(over: Partial<SessionBackend> = {}): SessionBackend & { refreshes: string[] } {
  const refreshes: string[] = [];
  return {
    refreshes,
    async refresh(token) {
      refreshes.push(token);
      return { accessToken: `access-${refreshes.length}`, refreshToken: `refresh-${refreshes.length}` };
    },
    async logout() {},
    isRejected: (error) => error instanceof Refused,
    ...over,
  };
}

describe('session', () => {
  it('keeps the access token in memory and the refresh token in the store', async () => {
    const store = memory();
    const session = createSession(store, backend());
    await session.start({ accessToken: 'a', refreshToken: 'r' });
    expect(session.getAccessToken()).toBe('a');
    expect(store.value).toBe('r');
    expect(session.status()).toBe('signedIn');
  });

  it('starts signed out when nothing is stored', async () => {
    const session = createSession(memory(), backend());
    await session.restore();
    expect(session.status()).toBe('signedOut');
  });

  it('restores a stored session', async () => {
    const store = memory('r0');
    const session = createSession(store, backend());
    await session.restore();
    expect(session.status()).toBe('signedIn');
    expect(store.value).toBe('refresh-1');
  });

  it('shares one refresh between callers, because each refresh token works only once', async () => {
    const api = backend();
    const session = createSession(memory('r0'), api);
    await Promise.all([session.refresh(), session.refresh(), session.refresh()]);
    expect(api.refreshes).toEqual(['r0']);
  });

  it('signs out when the server refuses the refresh token', async () => {
    const store = memory('r0');
    const session = createSession(store, backend({ refresh: async () => { throw new Refused(); } }));
    const seen: string[] = [];
    session.subscribe((status) => seen.push(status));
    await expect(session.refresh()).resolves.toBeNull();
    expect(store.value).toBeNull();
    expect(seen).toEqual(['signedOut']);
  });

  it('keeps the stored token when the server cannot be reached', async () => {
    const store = memory('r0');
    const session = createSession(store, backend({ refresh: async () => { throw new TypeError('offline'); } }));
    await session.restore();
    expect(session.status()).toBe('unreachable');
    expect(store.value).toBe('r0');
  });

  it('signs out even if telling the server fails', async () => {
    const store = memory('r0');
    const session = createSession(store, backend({ logout: async () => { throw new TypeError('offline'); } }));
    await session.restore();
    await session.end();
    expect(session.getAccessToken()).toBeNull();
    expect(store.value).toBeNull();
    expect(session.status()).toBe('signedOut');
  });

  it('does not come back to life when a refresh finishes after sign-out', async () => {
    const store = memory('r0');
    let release = () => {};
    const gate = new Promise<void>((resolve) => { release = resolve; });
    const session = createSession(store, backend({
      refresh: async () => { await gate; return { accessToken: 'late', refreshToken: 'late-r' }; },
    }));
    const pending = session.refresh();
    await Promise.resolve();
    await session.end();
    release();
    await expect(pending).resolves.toBeNull();
    expect(store.value).toBeNull();
    expect(session.status()).toBe('signedOut');
  });
});
