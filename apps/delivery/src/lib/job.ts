import type { AssignmentStatus, Job, PastDelivery } from '@abhikitchen/api-client';

const LABELS: Record<AssignmentStatus, string> = {
  REQUESTED: 'New request',
  ACCEPTED: 'Collect from the kitchen',
  PICKED_UP: 'Food picked up',
  OUT_FOR_DELIVERY: 'On the way',
  DELIVERED: 'Delivered',
  REJECTED: 'Declined',
  CANCELLED: 'Cancelled',
  FAILED: 'Not delivered',
};

export const jobLabel = (status: AssignmentStatus) => LABELS[status] ?? status;

export type Tone = 'active' | 'success' | 'stopped';

export function jobTone(status: AssignmentStatus): Tone {
  if (status === 'DELIVERED') return 'success';
  return status === 'REJECTED' || status === 'CANCELLED' || status === 'FAILED' ? 'stopped' : 'active';
}

const UNDER_WAY: AssignmentStatus[] = ['ACCEPTED', 'PICKED_UP', 'OUT_FOR_DELIVERY'];

/** Location is shared from acceptance until the delivery ends, and at no other time (PRD 6.4). */
export const isUnderWay = (status: AssignmentStatus) => UNDER_WAY.includes(status);

export const currentJob = (jobs: Job[]) => jobs.find((job) => isUnderWay(job.status));
export const requests = (jobs: Job[]) => jobs.filter((job) => job.status === 'REQUESTED');

export type JobScreenName = 'NewAssignment' | 'AssignmentDetail' | 'Pickup' | 'Navigation' | 'LiveTracking' | 'DeliveryOtp';

/** Where a delivery at this step belongs; null once it is over. */
export function screenFor(status: AssignmentStatus): JobScreenName | null {
  if (status === 'REQUESTED') return 'NewAssignment';
  if (status === 'ACCEPTED') return 'AssignmentDetail';
  return status === 'PICKED_UP' || status === 'OUT_FOR_DELIVERY' ? 'LiveTracking' : null;
}

const IST_OFFSET_MS = 330 * 60_000;
const indianDay = (at: number) => new Date(at + IST_OFFSET_MS).toISOString().slice(0, 10);

/** Deliveries handed over today, Indian time, among those loaded. */
export function deliveredToday(past: PastDelivery[], now = Date.now()): number {
  const today = indianDay(now);
  return past.filter((p) => p.status === 'DELIVERED' && !!p.deliveredAt && indianDay(Date.parse(p.deliveredAt)) === today).length;
}

/** Opens turn-by-turn directions in the maps app on the phone; needs no key. */
export const directionsUrl = (place: { latitude: number; longitude: number }) =>
  `https://www.google.com/maps/dir/?api=1&destination=${place.latitude},${place.longitude}`;

export const addressText = (address: NonNullable<Job['address']>) =>
  [address.houseNo, address.street, address.landmark, address.city, address.state, address.pincode]
    .filter((part) => !!part?.trim())
    .join(', ');
