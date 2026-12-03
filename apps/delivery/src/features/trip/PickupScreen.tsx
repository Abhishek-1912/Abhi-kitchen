import type { Job } from '@abhikitchen/api-client';
import { Button, Card, colors, Notice, Screen, Text, useConfirm } from '@abhikitchen/ui-native';
import { useNavigation } from '@react-navigation/native';
import type { AppProps } from '../../app/types';
import { CallKitchen, JobScreen, useJobStep } from '../../components/JobScreen';
import { Items, JobHeading } from '../../components/JobSummary';
import { SharingNotice } from '../../components/LocationSharing';
import { errorMessage } from '../../services/api';

/** Screen 6: check the food and confirm it has left the kitchen. */
export function PickupScreen({ route }: AppProps<'Pickup'>) {
  return <JobScreen id={route.params.id} steps={['ACCEPTED']}>{(job) => <Pickup job={job} />}</JobScreen>;
}

function Pickup({ job }: { job: Job }) {
  const navigation = useNavigation();
  const confirm = useConfirm();
  const pickup = useJobStep((api) => api.delivery.pickup(job.id));
  const collected = async () => {
    if (await confirm({ title: `Picked up ${job.orderNumber}?`, message: 'Check that every item is in the bag.', confirm: 'Yes, picked up' })) pickup.mutate();
  };
  return (
    <Screen
      footer={
        <>
          {pickup.error ? <Notice tone="stopped" text={errorMessage(pickup.error)} /> : null}
          <Button title="I have picked up the food" busy={pickup.isPending} onPress={() => void collected()} />
        </>
      }
    >
      <JobHeading job={job} />
      <SharingNotice />
      <Card>
        <Text variant="label" color={colors.textMuted}>Pick up from</Text>
        <Text variant="title">{job.pickup?.name ?? 'Abhi Kitchen'}</Text>
        <Button title="Navigate to the kitchen" kind="secondary" compact onPress={() => navigation.navigate('Navigation', { id: job.id })} />
      </Card>
      <Items job={job} />
      <CallKitchen job={job} />
    </Screen>
  );
}
