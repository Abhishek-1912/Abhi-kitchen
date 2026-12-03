import { useAddresses } from '@abhikitchen/api-client';
import { randomUUID } from 'expo-crypto';
import { createContext, useContext, useMemo, useState, type ReactNode } from 'react';
import { createCheckoutKeys } from '../lib/checkoutKey';
import { api } from '../services/api';

interface Choices {
  addressId: string | null;
  couponCode: string | null;
  instructions: string;
}

interface Checkout extends Choices {
  chooseAddress(id: string | null): void;
  applyCoupon(code: string | null): void;
  setInstructions(text: string): void;
  keys: ReturnType<typeof createCheckoutKeys>;
  reset(): void;
}

const Context = createContext<Checkout | null>(null);
const EMPTY: Choices = { addressId: null, couponCode: null, instructions: '' };

/** What the customer has chosen on the way to placing an order. The cart itself lives on the server. */
export function CheckoutProvider({ children }: { children: ReactNode }) {
  const [choices, setChoices] = useState(EMPTY);
  const keys = useMemo(() => createCheckoutKeys(randomUUID), []);
  const value = useMemo<Checkout>(
    () => ({
      ...choices,
      keys,
      chooseAddress: (addressId) => setChoices((c) => ({ ...c, addressId })),
      applyCoupon: (couponCode) => setChoices((c) => ({ ...c, couponCode })),
      setInstructions: (instructions) => setChoices((c) => ({ ...c, instructions })),
      reset: () => {
        keys.reset();
        // The address stays chosen for the next order; the coupon and note belonged to this one.
        setChoices((c) => ({ ...EMPTY, addressId: c.addressId }));
      },
    }),
    [choices, keys],
  );
  return <Context.Provider value={value}>{children}</Context.Provider>;
}

export function useCheckout() {
  const checkout = useContext(Context);
  if (!checkout) throw new Error('CheckoutProvider is missing');
  return checkout;
}

/** The chosen delivery address: the one picked, else the default. */
export function useDeliveryAddress() {
  const { addressId } = useCheckout();
  const addresses = useAddresses(api);
  const list = addresses.data ?? [];
  return { addresses, address: list.find((a) => a.id === addressId) ?? list.find((a) => a.isDefault) ?? list[0] ?? null };
}
