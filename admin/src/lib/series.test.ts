import { describe, expect, it } from 'vitest';
import { bucketStarts, niceMax } from './series';

describe('the time axis of a report chart', () => {
  it('names every day in the period, including days with no orders', () => {
    expect(bucketStarts('2026-02-27', '2026-03-02', 'day')).toEqual(['2026-02-27', '2026-02-28', '2026-03-01', '2026-03-02']);
  });

  it('starts weeks on Monday, as the server does', () => {
    // 3 Dec 2026 is a Thursday.
    expect(bucketStarts('2026-12-03', '2026-12-14', 'week')).toEqual(['2026-11-30', '2026-12-07', '2026-12-14']);
  });

  it('starts months on the first, across a year end', () => {
    expect(bucketStarts('2026-11-15', '2027-01-02', 'month')).toEqual(['2026-11-01', '2026-12-01', '2027-01-01']);
  });
});

describe('the top of a report chart', () => {
  it('rounds up to a clean number', () => {
    expect([niceMax(0), niceMax(3), niceMax(17), niceMax(4210)]).toEqual([1, 4, 20, 5000]);
  });
});
