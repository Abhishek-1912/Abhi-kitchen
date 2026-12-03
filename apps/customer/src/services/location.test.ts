import { beforeEach, describe, expect, it, vi } from 'vitest';
import { currentLocation, locateAddress } from './location';

const phone = vi.hoisted(() => ({ os: 'android', granted: false, allow: false, asked: 0 }));

vi.mock('react-native', () => ({ Platform: { get OS() { return phone.os; } } }));

// Stands in for the native module, including Android's rule that its geocoder needs location permission.
vi.mock('expo-location', () => ({
  Accuracy: { Balanced: 3 },
  requestForegroundPermissionsAsync: async () => {
    phone.asked += 1;
    phone.granted ||= phone.allow;
    return { granted: phone.granted };
  },
  geocodeAsync: async (text: string) => {
    if (phone.os === 'android' && !phone.granted) throw new Error('Not authorized to use location services');
    return text === 'nowhere' ? [] : [{ latitude: 12.97161234, longitude: 77.64121234 }];
  },
}));

beforeEach(() => Object.assign(phone, { os: 'android', granted: false, allow: false, asked: 0 }));

describe('looking up a typed address', () => {
  it('asks for location permission on Android, then finds the address', async () => {
    phone.allow = true;
    await expect(locateAddress('100 Feet Road')).resolves.toEqual({ latitude: 12.971612, longitude: 77.641212 });
    expect(phone.asked).toBe(1);
  });

  it('says permission is needed when the customer refuses it on Android', async () => {
    await expect(locateAddress('100 Feet Road')).rejects.toThrow(/needs location permission.*settings/i);
  });

  it('does not ask on iOS, where the lookup works without it', async () => {
    phone.os = 'ios';
    await expect(locateAddress('100 Feet Road')).resolves.not.toBeNull();
    expect(phone.asked).toBe(0);
  });

  it('still reports an unknown address as not found', async () => {
    phone.allow = true;
    await expect(locateAddress('nowhere')).resolves.toBeNull();
  });
});

describe('using the current location without permission', () => {
  it('does not offer the typed address as a way around it on Android', async () => {
    await expect(currentLocation()).rejects.toThrow(/permission is off/i);
    await expect(currentLocation()).rejects.not.toThrow(/typed address/i);
  });

  it('still offers the typed address on iOS', async () => {
    phone.os = 'ios';
    await expect(currentLocation()).rejects.toThrow(/typed address/i);
  });
});
