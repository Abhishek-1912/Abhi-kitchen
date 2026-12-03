import type { Job } from '@abhikitchen/api-client';
import { Button, Card, colors, Screen, Text } from '@abhikitchen/ui-native';
import { StackActions, useNavigation } from '@react-navigation/native';
import { Linking } from 'react-native';
import type { AppProps } from '../../app/types';
import { CallKitchen, JobScreen } from '../../components/JobScreen';
import { Items, JobHeading, Money } from '../../components/JobSummary';
import { SharingNotice } from '../../components/LocationSharing';
import { addressText } from '../../lib/job';

/** Screen 5: everything about the delivery, from acceptance until it ends. */
export function AssignmentDetailScreen({ route }: AppProps<'AssignmentDetail'>) {
  return (
    <JobScreen id={route.params.id} steps={['ACCEPTED', 'PICKED_UP', 'OUT_FOR_DELIVERY']}>
      {(job) => <Details job={job} />}
    </JobScreen>
  );
}

function Details({ job }: { job: Job }) {
  const navigation = useNavigation();
  const atKitchen = job.status === 'ACCEPTED';
  return (
    <Screen footer={<Button title={atKitchen ? 'Go to pickup' : 'Back to trip'} onPress={() => navigation.dispatch(atKitchen ? StackActions.push('Pickup', { id: job.id }) : StackActions.popTo('LiveTracking', { id: job.id }))} />}>
      <JobHeading job={job} />
      <SharingNotice />
      {job.customer ? (
        <Card>
          <Text variant="label" color={colors.textMuted}>Deliver to</Text>
          <Text variant="title">{job.customer.name}</Text>
          {job.address ? <Text>{addressText(job.address)}</Text> : null}
          <Button title={`Call ${job.customer.phone}`} kind="secondary" compact onPress={() => void Linking.openURL(`tel:${job.customer!.phone}`)} />
        </Card>
      ) : null}
      {job.instructions ? (
        <Card>
          <Text variant="label" color={colors.textMuted}>Instructions</Text>
          <Text>{job.instructions}</Text>
        </Card>
      ) : null}
      <Items job={job} />
      <Money job={job} />
      <CallKitchen job={job} />
    </Screen>
  );
}
