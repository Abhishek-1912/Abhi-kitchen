import { ApiError, createApiClient } from '@abhikitchen/api-client';
import { createSession, type Tokens } from '@abhikitchen/auth';
import { QueryClient } from '@tanstack/react-query';
import { Platform } from 'react-native';
import { tokenStore } from './tokenStore';

// The Android emulator reaches this computer at 10.0.2.2. A real phone needs EXPO_PUBLIC_API_URL.
const localApi = Platform.OS === 'android' ? 'http://10.0.2.2:8095' : 'http://localhost:8095';
export const API_URL = process.env.EXPO_PUBLIC_API_URL ?? localApi;

const signIn = createApiClient(API_URL).auth;

export const session = createSession(tokenStore, {
  refresh: async (token) => (await signIn.refresh(token)) as Tokens,
  logout: (token) => signIn.logout(token),
  isRejected: (error) => error instanceof ApiError && [400, 401, 403].includes(error.status),
});

export const api = createApiClient(API_URL, undefined, session);

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 15_000,
      // A refusal will be refused again; only an unreachable or failing server is worth another try.
      retry: (failures, error) => failures < 2 && !(error instanceof ApiError && error.status >= 400 && error.status < 500),
    },
  },
});

export const errorMessage = (error: unknown) =>
  error instanceof ApiError ? error.message : 'Something went wrong. Please try again.';

export const fieldErrors = (error: unknown): Record<string, string> => (error instanceof ApiError ? error.fieldErrors : {});
