import { ApiError, type LocationPoint } from '@abhikitchen/api-client';

/** About an hour of points at one every five seconds; beyond that the oldest are let go. */
const LIMIT = 720;

export interface QueueState {
  waiting: number;
  lastSentAt: string | null;
}

/**
 * Positions are sent one at a time, oldest first. Those that cannot reach the server wait for the next
 * attempt, so a gap in the network does not lose the trail (PRD 18.3).
 */
export function createLocationQueue(send: (point: LocationPoint) => Promise<void>, onRefused: () => void) {
  let points: LocationPoint[] = [];
  let lastSentAt: string | null = null;
  let state: QueueState = { waiting: 0, lastSentAt };
  let sending: Promise<void> | null = null;
  const listeners = new Set<() => void>();

  function changed() {
    state = { waiting: points.length, lastSentAt };
    listeners.forEach((listener) => listener());
  }

  function remove(point: LocationPoint) {
    points = points.filter((p) => p !== point);
    changed();
  }

  async function drain() {
    while (points.length) {
      const point = points[0];
      try {
        await send(point);
        lastSentAt = point.recordedAt;
        remove(point);
      } catch (error) {
        const status = error instanceof ApiError ? error.status : 0;
        // No delivery under way, or no longer allowed: nothing here will ever be accepted.
        if (status === 401 || status === 403 || status === 409) {
          points = [];
          changed();
          onRefused();
          return;
        }
        // This one point is unusable; the rest may be fine.
        if (status === 400) remove(point);
        else return;
      }
    }
  }

  return {
    state: () => state,
    subscribe(listener: () => void) {
      listeners.add(listener);
      return () => void listeners.delete(listener);
    },
    add(next: LocationPoint[]) {
      points = [...points, ...next].slice(-LIMIT);
      changed();
    },
    flush(): Promise<void> {
      sending ??= drain().finally(() => {
        sending = null;
      });
      return sending;
    },
    clear() {
      points = [];
      lastSentAt = null;
      changed();
    },
  };
}
