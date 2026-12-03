import { describe, expect, it } from 'vitest';
import { fromIstInput, isAmount, istDay, toIstInput } from './forms';

describe('dates are Indian time whatever the computer is set to', () => {
  it('shows a stored moment as Indian time', () => {
    expect(toIstInput('2026-12-03T20:00:00Z')).toBe('2026-12-04T01:30');
  });

  it('sends what was typed as Indian time', () => {
    expect(fromIstInput('2026-12-04T01:30')).toBe('2026-12-03T20:00:00.000Z');
  });

  it('knows which day it is in India, and days before it', () => {
    const now = new Date('2026-12-03T20:00:00Z');
    expect(istDay(0, now)).toBe('2026-12-04');
    expect(istDay(-6, now)).toBe('2026-11-28');
  });
});

describe('amounts', () => {
  it('accepts rupees with up to two decimals and nothing else', () => {
    for (const good of ['0', '349', '29.5', '29.50']) expect(isAmount(good)).toBe(true);
    for (const bad of ['', '-1', '1,000', '2.505', 'ten', '1e3']) expect(isAmount(bad)).toBe(false);
  });
});
