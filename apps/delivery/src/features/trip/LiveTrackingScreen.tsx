import { dateTime, rupees, useTracking, type Job } from '@abhikitchen/api-client';
import { Button, Card, colors, Notice, PinMap, Screen, Text, type Pin } from '@abhikitchen/ui-native';
import { useIsFocused, useNavigation } from '@react-navigation/native';
import type { AppProps } from '../../app/types';
import { CallKitchen, JobScreen, useJobStep } from '../../components/JobScreen';
import { JobHeading } from '../../components/JobSummary';
import { SharingNotice } from '../../components/LocationSharing';
import { addressText } from '../../lib/job';
import { api, errorMessage } from '../../services/api';

/** Screen 8: the trip, with the position the customer is being shown. */
export function LiveTrackingScreen({ route }: AppProps<'LiveTracking'>) {
  return (
    <JobScreen id={route.params.id} steps={['PICKED_UP', 'OUT_FOR_DELIVERY']}>
      {(job) => <Trip job={job} />}
    </JobScreen>
  );
}

function Trip({ job }: { job: Job }) {
  const navigation = useNavigation();
  const focused = useIsFocused();
  const tracking = useTracking(api, job.orderId, focused ? 7_000 : false);
  const start = useJobStep((client) => client.delivery.startTrip(job.id));
  const moving = job.status === 'OUT_FOR_DELIVERY';
  const sent = tracking.data?.location;
  const pins: Pin[] = [
    ...(job.pickup ? [{ id: 'kitchen' as const, latitude: job.pickup.latitude, longitude: job.pickup.longitude, title: job.pickup.name }] : []),
    ...(job.address ? [{ id: 'home' as const, latitude: job.address.latitude, longitude: job.address.longitude, title: job.customer?.name ?? 'Customer' }] : []),
    ...(sent ? [{ id: 'rider' as const, latitude: sent.latitude, longitude: sent.longitude, title: 'You' }] : []),
  ];
  return (
    <Screen
      footer={
        <>
          {start.error ? <Notice tone="stopped" text={errorMessage(start.error)} /> : null}
          {moving ? (
            <Button title="I have arrived: enter delivery code" onPress={() => navigation.navigate('DeliveryOtp', { id: job.id })} />
          ) : (
            <Button title="Start trip" busy={start.isPending} onPress={() => start.mutate()} />
          )}
        </>
      }
    >
      <JobHeading job={job} />
      <SharingNotice />
      <PinMap pins={pins} height={240} />
      <Card>
        <Text variant="small" color={colors.textMuted} accessibilityLiveRegion="polite">
          {sent ? `Your position was last received at ${dateTime(sent.recordedAt)}.` : 'The server has not received your position yet.'}
        </Text>
      </Card>
      <Card>
        <Text variant="label" color={colors.textMuted}>Deliver to</Text>
        <Text variant="title">{job.customer?.name}</Text>
        {job.address ? <Text>{addressText(job.address)}</Text> : null}
        {job.cashToCollect ? <Text variant="label">Collect {rupees(job.cashToCollect)} in cash</Text> : null}
        <Button title="Navigate to the customer" kind="secondary" compact onPress={() => navigation.navigate('Navigation', { id: job.id })} />
        <Button title="Delivery details" kind="text" onPress={() => navigation.navigate('AssignmentDetail', { id: job.id })} />
      </Card>
      <CallKitchen job={job} />
    </Screen>
  );
}
