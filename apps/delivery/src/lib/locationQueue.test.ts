import { ApiError, type LocationPoint } from '@abhikitchen/api-client';
import { describe, expect, it, vi } from 'vitest';
import { createLocationQueue } from './locationQueue';

const point = (second: number): LocationPoint => ({ latitude: 12, longitude: 77, recordedAt: `2026-12-03T10:00:${String(second).padStart(2, '0')}Z` });

describe('location queue', () => {
  it('keeps points while offline and sends them in order once back', async () => {
    let online = false;
    const sent: string[] = [];
    const queue = createLocationQueue(async (p) => {
      if (!online) throw new ApiError(0, 'NETWORK', 'offline');
      sent.push(p.recordedAt);
    }, () => {});
    queue.add([point(1), point(2)]);
    await queue.flush();
    expect(queue.state().waiting).toBe(2);
    online = true;
    queue.add([point(3)]);
    await queue.flush();
    expect(sent).toEqual([point(1), point(2), point(3)].map((p) => p.recordedAt));
    expect(queue.state()).toEqual({ waiting: 0, lastSentAt: point(3).recordedAt });
  });

  it('drops everything and says so when there is no delivery', async () => {
    const refused = vi.fn();
    const queue = createLocationQueue(async () => { throw new ApiError(409, 'NO_ACTIVE_DELIVERY', 'none'); }, refused);
    queue.add([point(1), point(2)]);
    await queue.flush();
    expect(queue.state().waiting).toBe(0);
    expect(refused).toHaveBeenCalledOnce();
  });

  it('skips only a point the server calls invalid', async () => {
    const sent: string[] = [];
    const queue = createLocationQueue(async (p) => {
      if (p.recordedAt === point(1).recordedAt) throw new ApiError(400, 'LOCATION_TIME_INVALID', 'old');
      sent.push(p.recordedAt);
    }, () => {});
    queue.add([point(1), point(2)]);
    await queue.flush();
    expect(sent).toEqual([point(2).recordedAt]);
  });

  it('sends each point once when asked twice at the same time', async () => {
    let calls = 0;
    const queue = createLocationQueue(async () => { calls++; }, () => {});
    queue.add([point(1), point(2)]);
    await Promise.all([queue.flush(), queue.flush()]);
    expect(calls).toBe(2);
  });

  it('limits what it holds, letting the oldest go', () => {
    const queue = createLocationQueue(async () => {}, () => {});
    queue.add(Array.from({ length: 800 }, (_, i) => point(i % 60)));
    expect(queue.state().waiting).toBe(720);
  });
});
