import { ApiError, createApiClient, type Me } from '@abhikitchen/api-client';
import { createSession, type TokenStore } from '@abhikitchen/auth';
import { QueryClient } from '@tanstack/react-query';

export const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8095';

/**
 * The refresh token is an HttpOnly cookie that scripts cannot read (PRD 17.1), so all that is kept here is
 * whether someone signed in.
 */
const FLAG = 'abhikitchen.signedIn';
const cookieStore: TokenStore = {
  getRefreshToken: async () => localStorage.getItem(FLAG),
  setRefreshToken: async () => localStorage.setItem(FLAG, 'cookie'),
  clear: async () => localStorage.removeItem(FLAG),
};

const withCookie: typeof fetch = (input, init) => fetch(input, { ...init, credentials: 'include' });
const signIn = createApiClient(API_URL, withCookie).auth;

/** The server accepts each refresh token once, so two open tabs must take turns. */
const oneTabAtATime = <T>(work: () => Promise<T>): Promise<T> =>
  navigator.locks ? (navigator.locks.request('abhikitchen.refresh', work) as Promise<T>) : work();

export const session = createSession(cookieStore, {
  refresh: () => oneTabAtATime(async () => ({ accessToken: (await signIn.refresh()).accessToken!, refreshToken: 'cookie' })),
  logout: () => signIn.logout(),
  isRejected: (error) => error instanceof ApiError && [400, 401, 403].includes(error.status),
});

export const api = createApiClient(API_URL, withCookie, session);

export async function logIn(email: string, password: string): Promise<Me> {
  const result = await signIn.login(email, password);
  await session.start({ accessToken: result.accessToken!, refreshToken: 'cookie' });
  return api.auth.me();
}

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 10_000,
      retry: (failures, error) => failures < 2 && !(error instanceof ApiError && error.status >= 400 && error.status < 500),
    },
  },
});

export { errorMessage, fieldErrors } from '@abhikitchen/api-client';
