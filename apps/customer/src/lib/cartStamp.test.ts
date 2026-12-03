import { describe, expect, it } from 'vitest';
import { cartStamp } from './cartStamp';
import type { Cart, CartLine } from '@abhikitchen/api-client';

const line: CartLine = { id: 'l1', foodItemId: 'f1', name: 'Dosa', imageUrl: null, quantity: 1, addons: [{ id: 'b', name: 'B', price: '1.00' }, { id: 'a', name: 'A', price: '1.00' }], unitPrice: '10.00', lineTotal: '10.00', orderable: true, problem: null };
const cart = (...items: CartLine[]): Cart => ({ items, itemCount: items.length, subtotal: '10.00', hasProblems: false });

describe('cart stamp', () => {
  it('changes with quantity and price', () => {
    expect(cartStamp(cart(line))).not.toBe(cartStamp(cart({ ...line, quantity: 2 })));
    expect(cartStamp(cart(line))).not.toBe(cartStamp(cart({ ...line, lineTotal: '12.00' })));
  });
  it('ignores the order add-ons are listed in', () => {
    expect(cartStamp(cart(line))).toBe(cartStamp(cart({ ...line, addons: [...line.addons].reverse() })));
  });
});
