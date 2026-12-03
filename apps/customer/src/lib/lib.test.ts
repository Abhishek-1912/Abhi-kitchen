import { describe, expect, it } from 'vitest';
import { addonProblem, toggleAddon } from './addons';
import { createCheckoutKeys } from './checkoutKey';
import { contactProblem, normaliseMobile } from './contact';
import { rupees } from './money';
import { statusLabel, trackingSteps, isLive } from './orderStatus';
import { offerSummary, kitchenNotice } from './offers';
import { clockTime, dateTime } from './time';
import type { AddonGroup } from '@abhikitchen/api-client';

describe('rupees', () => {
  it('drops empty paise and groups digits the Indian way', () => {
    expect(rupees('349.00')).toBe('₹349');
    expect(rupees('1240.50')).toBe('₹1,240.50');
    expect(rupees('1234567.00')).toBe('₹12,34,567');
  });
  it('shows a dash when there is no amount', () => {
    expect(rupees(null)).toBe('—');
  });
});

describe('order status', () => {
  it('names statuses in plain words', () => {
    expect(statusLabel('OUT_FOR_DELIVERY')).toBe('On the way');
    expect(statusLabel('READY_FOR_PICKUP')).toBe('Ready');
  });
  it('marks progress through the delivery', () => {
    const steps = trackingSteps('PREPARING');
    expect(steps.map((s) => s.state)).toEqual(['done', 'done', 'current', 'todo', 'todo', 'todo']);
  });
  it('treats a delivery still being assigned as ready', () => {
    expect(trackingSteps('DELIVERY_ASSIGNED').find((s) => s.state === 'current')?.status).toBe('READY_FOR_PICKUP');
  });
  it('finishes every step once delivered', () => {
    expect(trackingSteps('DELIVERED').every((s) => s.state === 'done')).toBe(true);
  });
  it('knows which orders are still moving', () => {
    expect(isLive('PLACED')).toBe(true);
    expect(isLive('DELIVERED')).toBe(false);
    expect(isLive('CANCELLED')).toBe(false);
  });
});

const group = (id: string, minSelect: number, maxSelect: number, ids: string[]): AddonGroup => ({
  id, name: id, minSelect, maxSelect,
  addons: ids.map((a) => ({ id: a, groupId: id, name: a, price: '10.00', active: true })),
});

describe('add-ons', () => {
  const size = group('Size', 1, 1, ['half', 'full']);
  const extras = group('Extras', 0, 2, ['raita', 'egg', 'papad']);
  it('swaps the choice in a pick-one group', () => {
    expect(toggleAddon(size, ['half'], 'full')).toEqual(['full']);
  });
  it('will not go past the limit of a group', () => {
    expect(toggleAddon(extras, ['raita', 'egg'], 'papad')).toEqual(['raita', 'egg']);
    expect(toggleAddon(extras, ['raita', 'egg'], 'egg')).toEqual(['raita']);
  });
  it('leaves choices from other groups alone', () => {
    expect(toggleAddon(size, ['raita', 'half'], 'full')).toEqual(['raita', 'full']);
  });
  it('asks for a required choice', () => {
    expect(addonProblem([size, extras], [])).toBe('Choose 1 from Size');
    expect(addonProblem([size, extras], ['full'])).toBeNull();
  });
});

describe('contacts', () => {
  it('accepts Indian mobile numbers with or without the country code', () => {
    expect(normaliseMobile('+91 98765-43210')).toBe('9876543210');
    expect(contactProblem('MOBILE', '9876543210')).toBeNull();
    expect(contactProblem('MOBILE', '12345')).toBe('Enter a 10-digit Indian mobile number');
  });
  it('checks the shape of an email', () => {
    expect(contactProblem('EMAIL', 'a@b.in')).toBeNull();
    expect(contactProblem('EMAIL', 'a@b')).toBe('Enter a valid email address');
  });
});

describe('checkout keys', () => {
  it('reuses the key while the order is the same, so a retry cannot order twice', () => {
    let n = 0;
    const keys = createCheckoutKeys(() => `k${++n}`);
    expect(keys.keyFor('cart-a')).toBe('k1');
    expect(keys.keyFor('cart-a')).toBe('k1');
    expect(keys.keyFor('cart-b')).toBe('k2');
  });
  it('starts afresh after an order is placed', () => {
    let n = 0;
    const keys = createCheckoutKeys(() => `k${++n}`);
    keys.keyFor('cart-a');
    keys.reset();
    expect(keys.keyFor('cart-a')).toBe('k2');
  });
});

describe('offers and kitchen hours', () => {
  it('describes a percentage offer with its conditions', () => {
    expect(offerSummary({ code: 'ABHI20', discountType: 'PERCENTAGE', discountValue: '20.00', minOrderAmount: '300.00', maxDiscount: '120.00', expiryDate: '2026-12-31T18:29:00Z' }))
      .toBe('20% off up to ₹120 on orders above ₹300');
  });
  it('describes a flat offer without conditions', () => {
    expect(offerSummary({ code: 'FLAT50', discountType: 'FLAT', discountValue: '50.00', minOrderAmount: null, maxDiscount: null, expiryDate: '2026-12-31T18:29:00Z' }))
      .toBe('₹50 off');
  });
  const base = { configured: true, open: true, temporarilyClosed: false, openingTime: '11:00:00', closingTime: '23:00:00', minOrderValue: '0.00', deliveryCharge: '30.00', freeDeliveryThreshold: null, avgPrepTimeMin: 30, supportPhone: null, supportEmail: null };
  it('says nothing while the kitchen is open', () => {
    expect(kitchenNotice(base)).toBeNull();
  });
  it('explains why the kitchen is not taking orders', () => {
    expect(kitchenNotice({ ...base, open: false })).toBe('The kitchen is closed. Open 11:00 am to 11:00 pm.');
    expect(kitchenNotice({ ...base, open: false, temporarilyClosed: true })).toBe('The kitchen is closed for now.');
    expect(kitchenNotice({ ...base, configured: false, open: false })).toBe('The kitchen is not taking orders yet.');
  });
});

describe('times', () => {
  it('shows Indian time whatever the phone is set to', () => {
    expect(dateTime('2026-12-03T09:30:00Z')).toBe('3 Dec, 3:00 pm');
    expect(clockTime('00:05:00')).toBe('12:05 am');
  });
});
