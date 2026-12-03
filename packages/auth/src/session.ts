import type { TokenStore } from './index';

export type SessionStatus = 'restoring' | 'signedOut' | 'signedIn' | 'unreachable';

export interface Tokens {
  accessToken: string;
  refreshToken: string;
}

/** The server calls a session needs; each app supplies them from its API client. */
export interface SessionBackend {
  refresh(refreshToken: string): Promise<Tokens>;
  logout(refreshToken: string): Promise<void>;
  /** True when the server refused the token, as opposed to not being reached. */
  isRejected(error: unknown): boolean;
}

/** Access token in memory, refresh token in the device's secure store (PRD 17.1). */
export function createSession(store: TokenStore, backend: SessionBackend) {
  let access: string | null = null;
  let status: SessionStatus = 'restoring';
  // Rises whenever someone signs in or out, so a slow refresh cannot overwrite what came after it.
  let generation = 0;
  let refreshing: Promise<string | null> | null = null;
  const listeners = new Set<(status: SessionStatus) => void>();

  function become(next: SessionStatus) {
    if (next === status) return;
    status = next;
    listeners.forEach((listener) => listener(next));
  }

  async function forget() {
    generation++;
    access = null;
    await store.clear();
    become('signedOut');
  }

  async function renew(): Promise<string | null> {
    const started = generation;
    const stored = await store.getRefreshToken();
    if (!stored) {
      await forget();
      return null;
    }
    try {
      const tokens = await backend.refresh(stored);
      if (started !== generation) return null;
      await store.setRefreshToken(tokens.refreshToken);
      access = tokens.accessToken;
      become('signedIn');
      return access;
    } catch (error) {
      if (started !== generation) return null;
      if (!backend.isRejected(error)) throw error;
      await forget();
      return null;
    }
  }

  /** One refresh at a time: the server accepts each refresh token only once. */
  function refresh(): Promise<string | null> {
    refreshing ??= renew().finally(() => {
      refreshing = null;
    });
    return refreshing;
  }

  return {
    status: () => status,
    getAccessToken: () => access,
    refresh,
    subscribe(listener: (status: SessionStatus) => void) {
      listeners.add(listener);
      return () => void listeners.delete(listener);
    },
    async start(tokens: Tokens) {
      generation++;
      await store.setRefreshToken(tokens.refreshToken);
      access = tokens.accessToken;
      become('signedIn');
    },
    /** Called as the app opens. */
    async restore() {
      become('restoring');
      try {
        await refresh();
      } catch {
        become('unreachable');
      }
    },
    async end() {
      const stored = await store.getRefreshToken();
      await forget();
      if (stored) await backend.logout(stored).catch(() => {});
    },
  };
}

export type Session = ReturnType<typeof createSession>;
