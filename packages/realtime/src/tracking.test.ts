import { describe, expect, it } from 'vitest';
import { watchOrder, type TrackingSocket } from './index';

function socket() {
  const subscriptions: Record<string, (message: { body: string }) => void> = {};
  const state = { active: false };
  const fake: TrackingSocket = {
    activate: () => { state.active = true; },
    deactivate: async () => { state.active = false; },
    subscribe: (destination, handler) => { subscriptions[destination] = handler; },
  };
  return { fake, subscriptions, state };
}

describe('watching an order', () => {
  it('subscribes to the order topic once connected and passes updates on', () => {
    const { fake, subscriptions, state } = socket();
    const seen: unknown[] = [];
    const live: boolean[] = [];
    watchOrder(fake, 'o1', { onUpdate: (u) => seen.push(u), onLive: (v) => live.push(v) });
    expect(state.active).toBe(true);
    fake.onConnect!();
    subscriptions['/topic/orders/o1/tracking']({ body: '{"type":"STATUS","orderId":"o1","orderStatus":"PICKED_UP"}' });
    expect(seen).toEqual([{ type: 'STATUS', orderId: 'o1', orderStatus: 'PICKED_UP' }]);
    expect(live).toEqual([true]);
  });

  it('ignores a message it cannot read', () => {
    const { fake, subscriptions } = socket();
    const seen: unknown[] = [];
    watchOrder(fake, 'o1', { onUpdate: (u) => seen.push(u), onLive: () => {} });
    fake.onConnect!();
    subscriptions['/topic/orders/o1/tracking']({ body: 'not json' });
    expect(seen).toEqual([]);
  });

  it('says when the connection drops and goes quiet once stopped', () => {
    const { fake, state } = socket();
    const live: boolean[] = [];
    const stop = watchOrder(fake, 'o1', { onUpdate: () => {}, onLive: (v) => live.push(v) });
    fake.onConnect!();
    fake.onWebSocketClose!();
    expect(live).toEqual([true, false]);
    stop();
    expect(state.active).toBe(false);
    fake.onWebSocketClose!();
    expect(live).toEqual([true, false]);
  });
});
