import { describe, expect, it } from 'vitest';
import { canAccessAdminArea } from './index';

describe('canAccessAdminArea', () => {
  it('lets admins into every area', () => {
    expect(canAccessAdminArea('ADMIN', 'management')).toBe(true);
  });
  it('limits kitchen staff to the board and order detail', () => {
    expect(canAccessAdminArea('KITCHEN_STAFF', 'kitchen')).toBe(true);
    expect(canAccessAdminArea('KITCHEN_STAFF', 'orderDetail')).toBe(true);
    expect(canAccessAdminArea('KITCHEN_STAFF', 'management')).toBe(false);
  });
  it('keeps customers and partners out', () => {
    expect(canAccessAdminArea('CUSTOMER', 'kitchen')).toBe(false);
    expect(canAccessAdminArea('DELIVERY_PARTNER', 'orderDetail')).toBe(false);
  });
});
