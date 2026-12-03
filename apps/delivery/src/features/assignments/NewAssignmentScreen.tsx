import { dateTime, type Job } from '@abhikitchen/api-client';
import { Button, Card, colors, Field, Notice, Screen, Text, useConfirm, useToast } from '@abhikitchen/ui-native';
import { StackActions, useNavigation } from '@react-navigation/native';
import { useState } from 'react';
import type { AppProps } from '../../app/types';
import { JobScreen, useJobStep } from '../../components/JobScreen';
import { JobHeading, Money } from '../../components/JobSummary';
import { errorMessage } from '../../services/api';
import { askForLocation } from '../../services/location';

/** Screen 4: accept or decline (PRD 6.3). */
export function NewAssignmentScreen({ route }: AppProps<'NewAssignment'>) {
  return <JobScreen id={route.params.id} steps={['REQUESTED']}>{(job) => <Request job={job} />}</JobScreen>;
}

function Request({ job }: { job: Job }) {
  const navigation = useNavigation();
  const toast = useToast();
  const confirm = useConfirm();
  const [declining, setDeclining] = useState(false);
  const [reason, setReason] = useState('');
  const accept = useJobStep(async (api) => {
    await askForLocation().catch(() => {});
    return api.delivery.accept(job.id);
  });
  const reject = useJobStep((api, why: string) => api.delivery.reject(job.id, why));
  const decline = async () => {
    if (!(await confirm({ title: 'Decline this delivery?', confirm: 'Decline', destructive: true }))) return;
    reject.mutate(reason.trim(), {
      onSuccess: () => {
        toast('Delivery declined');
        navigation.dispatch(StackActions.popTo('Tabs', { screen: 'Dashboard' }));
      },
    });
  };
  const failed = accept.error ?? reject.error;

  return (
    <Screen
      footer={
        <>
          {failed ? <Notice tone="stopped" text={errorMessage(failed)} /> : null}
          {declining ? (
            <>
              <Button title="Send and decline" kind="danger" busy={reject.isPending} disabled={!reason.trim()} onPress={() => void decline()} />
              <Button title="Go back" kind="text" onPress={() => setDeclining(false)} />
            </>
          ) : (
            <>
              <Button title="Accept delivery" busy={accept.isPending} onPress={() => accept.mutate()} />
              <Button title="Decline" kind="text" disabled={accept.isPending} onPress={() => setDeclining(true)} />
            </>
          )}
        </>
      }
    >
      <JobHeading job={job} />
      {declining ? <Field label="Why are you declining?" value={reason} onChangeText={setReason} multiline maxLength={500} autoFocus /> : null}
      <Card>
        <Text variant="label" color={colors.textMuted}>Pick up from</Text>
        <Text variant="title">{job.pickup?.name ?? 'Abhi Kitchen'}</Text>
        <Text variant="label" color={colors.textMuted}>Deliver to</Text>
        <Text>{job.area ?? 'Area not available'}</Text>
        <Text variant="small" color={colors.textMuted}>The customer’s name and full address are shown after you accept.</Text>
      </Card>
      <Money job={job} />
      <Text variant="small" color={colors.textMuted}>Sent {dateTime(job.assignedAt)}</Text>
    </Screen>
  );
}
