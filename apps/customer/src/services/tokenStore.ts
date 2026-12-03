import type { TokenStore } from '@abhikitchen/auth';
import * as SecureStore from 'expo-secure-store';

const KEY = 'abhikitchen.refresh';

/** Keychain on iOS, Keystore on Android (PRD 17.1). */
export const tokenStore: TokenStore = {
  getRefreshToken: () => SecureStore.getItemAsync(KEY),
  setRefreshToken: (token) => SecureStore.setItemAsync(KEY, token),
  clear: () => SecureStore.deleteItemAsync(KEY),
};
