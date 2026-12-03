import type { Cart } from '@abhikitchen/api-client';

/** Changes whenever anything that affects the price of the cart changes. */
export const cartStamp = (cart: Cart | undefined) =>
  cart ? cart.items.map((l) => `${l.foodItemId}:${l.quantity}:${l.addons.map((a) => a.id).sort().join('+')}:${l.lineTotal}`).join('|') : '';
