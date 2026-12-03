import type { Job } from '@abhikitchen/api-client';
import { Button, Card, colors, Notice, PinMap, Screen, Text, type Pin } from '@abhikitchen/ui-native';
import { useState } from 'react';
import { Linking } from 'react-native';
import type { AppProps } from '../../app/types';
import { JobScreen } from '../../components/JobScreen';
import { JobHeading } from '../../components/JobSummary';
import { SharingNotice } from '../../components/LocationSharing';
import { addressText, directionsUrl } from '../../lib/job';

/** Screen 7: the way to the kitchen before pickup, and to the customer after it. */
export function NavigationScreen({ route }: AppProps<'Navigation'>) {
  return (
    <JobScreen id={route.params.id} steps={['ACCEPTED', 'PICKED_UP', 'OUT_FOR_DELIVERY']}>
      {(job) => <Directions job={job} />}
    </JobScreen>
  );
}

function Directions({ job }: { job: Job }) {
  const [failed, setFailed] = useState(false);
  const toKitchen = job.status === 'ACCEPTED';
  const place = toKitchen ? job.pickup : job.address;
  const title = toKitchen ? (job.pickup?.name ?? 'Abhi Kitchen') : (job.customer?.name ?? 'Customer');
  const pins: Pin[] = place ? [{ id: toKitchen ? 'kitchen' : 'home', latitude: place.latitude, longitude: place.longitude, title }] : [];
  const open = () => {
    setFailed(false);
    Linking.openURL(directionsUrl(place!)).catch(() => setFailed(true));
  };
  return (
    <Screen
      footer={
        <>
          {failed ? <Notice tone="stopped" text="No app on this phone could open directions." /> : null}
          <Button title="Open directions in Maps" disabled={!place} onPress={open} />
        </>
      }
    >
      <JobHeading job={job} />
      <SharingNotice />
      <Card>
        <Text variant="label" color={colors.textMuted}>{toKitchen ? 'Pick up from' : 'Deliver to'}</Text>
        <Text variant="title">{title}</Text>
        {!toKitchen && job.address ? <Text>{addressText(job.address)}</Text> : null}
        {!place ? <Text color={colors.error}>The location is not available.</Text> : null}
      </Card>
      <PinMap pins={pins} height={280} />
    </Screen>
  );
}
