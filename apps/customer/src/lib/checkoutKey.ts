/**
 * Idempotency keys for placing orders. The same cart, address and coupon keep the same key, so retrying
 * after a lost reply returns the order already made. Anything different gets a new key.
 */
export function createCheckoutKeys(newKey: () => string) {
  let current: { signature: string; key: string } | null = null;
  return {
    keyFor(signature: string): string {
      if (current?.signature !== signature) current = { signature, key: newKey() };
      return current.key;
    },
    reset() {
      current = null;
    },
  };
}
