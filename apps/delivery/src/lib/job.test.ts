import type { Job, PastDelivery } from '@abhikitchen/api-client';
import { describe, expect, it } from 'vitest';
import { addressText, currentJob, deliveredToday, directionsUrl, isUnderWay, requests, screenFor } from './job';

const job = (status: Job['status']) => ({ id: status, status }) as Job;
const past = (status: PastDelivery['status'], deliveredAt: string | null) => ({ status, deliveredAt }) as PastDelivery;

describe('delivery steps', () => {
  it('shares location only from acceptance until the delivery ends', () => {
    expect((['ACCEPTED', 'PICKED_UP', 'OUT_FOR_DELIVERY'] as const).every(isUnderWay)).toBe(true);
    expect((['REQUESTED', 'DELIVERED', 'REJECTED', 'CANCELLED', 'FAILED'] as const).some(isUnderWay)).toBe(false);
  });

  it('separates the delivery under way from new requests', () => {
    const jobs = [job('REQUESTED'), job('PICKED_UP')];
    expect(currentJob(jobs)?.status).toBe('PICKED_UP');
    expect(requests(jobs)).toHaveLength(1);
    expect(currentJob([job('REQUESTED')])).toBeUndefined();
  });

  it('sends each step to its screen and finished deliveries nowhere', () => {
    expect(screenFor('REQUESTED')).toBe('NewAssignment');
    expect(screenFor('ACCEPTED')).toBe('AssignmentDetail');
    expect(screenFor('OUT_FOR_DELIVERY')).toBe('LiveTracking');
    expect(screenFor('CANCELLED')).toBeNull();
  });

  it('counts today by the Indian calendar day', () => {
    const now = Date.parse('2026-12-03T20:00:00Z'); // 4 December, 1:30 am in India
    const list = [past('DELIVERED', '2026-12-03T19:00:00Z'), past('DELIVERED', '2026-12-03T10:00:00Z'), past('CANCELLED', null)];
    expect(deliveredToday(list, now)).toBe(1);
  });

  it('builds directions and a one-line address', () => {
    expect(directionsUrl({ latitude: 12.97, longitude: 77.64 })).toBe('https://www.google.com/maps/dir/?api=1&destination=12.97,77.64');
    expect(addressText({ houseNo: '4', street: 'Palm Road', landmark: null, city: 'Bengaluru', state: 'Karnataka', pincode: '560038' } as never)).toBe('4, Palm Road, Bengaluru, Karnataka, 560038');
  });
});
