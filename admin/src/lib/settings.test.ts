import { describe, expect, it } from 'vitest';
import { toSettings, toSettingsDraft } from './settings';

const saved = {
  openingTime: '09:00:00', closingTime: '22:30:00', temporarilyClosed: false,
  kitchenLatitude: 12.9716, kitchenLongitude: 77.5946, serviceRadiusKm: 5,
  minOrderValue: 149, avgPrepTimeMin: 25, deliveryCharge: 0, freeDeliveryThreshold: null,
  taxRate: 5, supportPhone: null, supportEmail: 'help@example.test',
};

describe('kitchen settings form', () => {
  it('shows saved values as text, with times cut to hours and minutes', () => {
    const draft = toSettingsDraft(saved);
    expect(draft).toMatchObject({ openingTime: '09:00', closingTime: '22:30', deliveryCharge: '0', freeDeliveryThreshold: '', supportPhone: '' });
  });

  it('sends an empty optional field as nothing rather than as zero', () => {
    const sent = toSettings(toSettingsDraft(saved));
    expect(sent.freeDeliveryThreshold).toBeNull();
    expect(sent.supportPhone).toBeNull();
    expect(sent.deliveryCharge).toBe('0');
    expect(sent.avgPrepTimeMin).toBe(25);
  });

  it('starts a kitchen that has never saved settings with an empty form', () => {
    expect(toSettingsDraft(null)).toMatchObject({ openingTime: '', kitchenLatitude: '', temporarilyClosed: false });
  });
});
