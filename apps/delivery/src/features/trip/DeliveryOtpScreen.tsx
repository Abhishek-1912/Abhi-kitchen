import { rupees, type Job } from '@abhikitchen/api-client';
import { Button, Card, colors, Field, fonts, Notice, Screen, Text, useConfirm } from '@abhikitchen/ui-native';
import { useState } from 'react';
import { Linking } from 'react-native';
import type { AppProps } from '../../app/types';
import { CallKitchen, JobScreen, useJobStep } from '../../components/JobScreen';
import { JobHeading } from '../../components/JobSummary';
import { errorMessage } from '../../services/api';

/** Screen 9: cash first when it is due, then the customer's code (PRD 6.5). */
export function DeliveryOtpScreen({ route }: AppProps<'DeliveryOtp'>) {
  return <JobScreen id={route.params.id} steps={['OUT_FOR_DELIVERY']}>{(job) => <Handover job={job} />}</JobScreen>;
}

function Handover({ job }: { job: Job }) {
  const confirm = useConfirm();
  const [code, setCode] = useState('');
  const cash = useJobStep((api) => api.delivery.cashCollected(job.id));
  const complete = useJobStep((api, otp: string) => api.delivery.complete(job.id, otp));
  const due = job.cashToCollect;
  const collected = async () => {
    if (await confirm({ title: `Collected ${rupees(due)}?`, message: 'This records that you have the cash. It cannot be undone here.', confirm: 'Yes, I have the cash' })) cash.mutate();
  };
  const submit = () => complete.mutate(code, { onError: () => setCode('') });

  return (
    <Screen
      footer={
        due ? (
          <>
            {cash.error ? <Notice tone="stopped" text={errorMessage(cash.error)} /> : null}
            <Button title={`I collected ${rupees(due)}`} busy={cash.isPending} onPress={() => void collected()} />
          </>
        ) : (
          <Button title="Complete delivery" busy={complete.isPending} disabled={code.length !== 4} onPress={submit} />
        )
      }
    >
      <JobHeading job={job} />
      {due ? (
        <Card>
          <Text variant="section">First, collect {rupees(due)} in cash</Text>
          <Text color={colors.textMuted}>You can enter the delivery code once the cash is recorded.</Text>
        </Card>
      ) : (
        <>
          <Text color={colors.textMuted}>Ask {job.customer?.name ?? 'the customer'} for the 4-digit code shown in their app.</Text>
          <Field
            label="4-digit delivery code"
            value={code}
            onChangeText={(text) => {
              setCode(text.replace(/\D/g, '').slice(0, 4));
              if (text) complete.reset();
            }}
            keyboardType="number-pad"
            maxLength={4}
            style={{ fontFamily: fonts.mono, fontSize: 24, letterSpacing: 12 }}
            error={complete.error ? errorMessage(complete.error) : null}
          />
        </>
      )}
      {job.customer ? <Button title="Call the customer" kind="secondary" onPress={() => void Linking.openURL(`tel:${job.customer!.phone}`)} /> : null}
      <CallKitchen job={job} />
    </Screen>
  );
}
