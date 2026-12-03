export type Role = 'CUSTOMER' | 'ADMIN' | 'KITCHEN_STAFF' | 'DELIVERY_PARTNER';

/** Where the refresh token lives; each platform supplies its own secure implementation (PRD 17.1). */
export interface TokenStore {
  getRefreshToken(): Promise<string | null>;
  setRefreshToken(token: string): Promise<void>;
  clear(): Promise<void>;
}

export type AdminArea = 'kitchen' | 'orderDetail' | 'management';

/** Mirrors API role checks: kitchen staff see only the kitchen board and order detail (PRD 4.3). */
export function canAccessAdminArea(role: Role, area: AdminArea): boolean {
  if (role === 'ADMIN') return true;
  return role === 'KITCHEN_STAFF' && area !== 'management';
}

export * from './session';
