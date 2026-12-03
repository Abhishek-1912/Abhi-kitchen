import { useJobs } from '@abhikitchen/api-client';
import { Button, Card, colors, Notice, Text } from '@abhikitchen/ui-native';
import { useEffect, useSyncExternalStore } from 'react';
import { AppState, Linking } from 'react-native';
import { currentJob } from '../lib/job';
import { api } from '../services/api';
import { askForLocation, locationQueue, setSharing, sharingState, watchSharing } from '../services/location';

/** Keeps location sharing in step with the server's view of this partner's delivery. */
export function useLocationSync() {
  const jobs = useJobs(api).data;
  const wanted = jobs ? !!currentJob(jobs) : undefined;
  useEffect(() => {
    // Until the server has answered, whatever is running is left alone.
    if (wanted === undefined) return;
    void setSharing(wanted);
    // Android only lets the service start while the app is open, and settings may have changed meanwhile.
    const listener = AppState.addEventListener('change', (state) => {
      if (state === 'active') void setSharing(wanted);
    });
    return () => listener.remove();
  }, [wanted]);
}

export const useSharing = () => useSyncExternalStore(watchSharing, sharingState);

const allow = async () => {
  if (!(await askForLocation())) await Linking.openSettings();
  await setSharing(true);
};

/** Says whether the customer can follow this delivery, and what to do if they cannot. */
export function SharingNotice() {
  const sharing = useSharing();
  const queue = useSyncExternalStore(locationQueue.subscribe, locationQueue.state);
  if (sharing === 'on') {
    return queue.waiting > 1 ? (
      <Notice tone="active" text={`No connection. ${queue.waiting} positions are waiting to be sent.`} />
    ) : (
      <Notice tone="success" text="Sharing your location until this delivery ends." />
    );
  }
  const problem =
    sharing === 'denied'
      ? 'Location permission is off, so the customer cannot follow this delivery.'
      : sharing === 'gpsOff'
        ? 'Location is switched off on this phone. Turn it on to share this delivery.'
        : sharing === 'failed'
          ? 'Location sharing could not start.'
          : 'Location sharing has not started yet.';
  return (
    <Card>
      <Text variant="label" color={colors.error} accessibilityLiveRegion="polite">{problem}</Text>
      <Button title={sharing === 'denied' ? 'Allow location' : 'Try again'} kind="secondary" compact onPress={() => void (sharing === 'denied' ? allow() : setSharing(true))} />
    </Card>
  );
}
