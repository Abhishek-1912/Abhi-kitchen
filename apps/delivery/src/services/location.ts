import { colors } from '@abhikitchen/ui-native';
import * as Location from 'expo-location';
import * as TaskManager from 'expo-task-manager';
import { createLocationQueue } from '../lib/locationQueue';
import { api } from './api';

const TASK = 'abhikitchen-delivery-location';
const INTERVAL_MS = 7_000; // PRD 6.4 asks for 5 to 10 seconds.

export type Sharing = 'off' | 'on' | 'denied' | 'gpsOff' | 'failed';

let sharing: Sharing = 'off';
const listeners = new Set<() => void>();

function become(next: Sharing) {
  if (next === sharing) return;
  sharing = next;
  listeners.forEach((listener) => listener());
}

export const sharingState = () => sharing;
export const watchSharing = (listener: () => void) => {
  listeners.add(listener);
  return () => void listeners.delete(listener);
};

export const locationQueue = createLocationQueue(api.delivery.sendLocation, () => void setSharing(false));

const within = (value: number | null, max: number) => (value != null && value >= 0 && value <= max ? value : undefined);

// Must be defined as the app loads: Android may deliver positions while no screen is open.
TaskManager.defineTask<{ locations: Location.LocationObject[] }>(TASK, async ({ data, error }) => {
  if (error || !data) return;
  locationQueue.add(
    data.locations.map(({ coords, timestamp }) => ({
      latitude: coords.latitude,
      longitude: coords.longitude,
      accuracy: within(coords.accuracy, 100_000),
      heading: within(coords.heading, 360),
      recordedAt: new Date(timestamp).toISOString(),
    })),
  );
  await locationQueue.flush();
});

let turn: Promise<unknown> = Promise.resolve();

/**
 * Starts or stops the foreground service. It shows a notification for as long as it runs, and needs no
 * "allow all the time" permission. Calls take turns so that a start cannot overtake a stop.
 */
export function setSharing(wanted: boolean): Promise<unknown> {
  turn = turn.then(() => (wanted ? start() : stop())).catch(() => become(wanted ? 'failed' : 'off'));
  return turn;
}

async function start() {
  const permission = await Location.getForegroundPermissionsAsync();
  if (!permission.granted) return become('denied');
  if (!(await Location.hasServicesEnabledAsync())) return become('gpsOff');
  if (!(await Location.hasStartedLocationUpdatesAsync(TASK))) {
    await Location.startLocationUpdatesAsync(TASK, {
      accuracy: Location.Accuracy.High,
      timeInterval: INTERVAL_MS,
      distanceInterval: 0,
      foregroundService: {
        notificationTitle: 'Delivery in progress',
        notificationBody: 'Your location is shared until this delivery ends.',
        notificationColor: colors.primary,
      },
    });
  }
  become('on');
}

async function stop() {
  locationQueue.clear();
  if (await Location.hasStartedLocationUpdatesAsync(TASK)) await Location.stopLocationUpdatesAsync(TASK);
  become('off');
}

/** Asks for the permission. Returns false when only the phone's settings can grant it now. */
export async function askForLocation(): Promise<boolean> {
  const answer = await Location.requestForegroundPermissionsAsync();
  return answer.granted || answer.canAskAgain;
}
