import { keys, useProfile, type ContactChannel, type UserAccount } from '@abhikitchen/api-client';
import { Button, Card, Field, Notice, Text, colors } from '@abhikitchen/ui-native';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import type { AppProps } from '../../app/types';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { useToast } from '../../components/Toast';
import { contactProblem, normaliseMobile } from '../../lib/contact';
import { api, errorMessage, fieldErrors } from '../../services/api';
import { useCountdown } from '../auth/OtpScreen';

export function EditProfileScreen({ navigation }: AppProps<'EditProfile'>) {
  const profile = useProfile(api);
  return <QueryView query={profile}>{(user) => <Form user={user} done={() => navigation.goBack()} />}</QueryView>;
}

const clean = (channel: ContactChannel, value: string) => (channel === 'MOBILE' ? normaliseMobile(value) : value.trim().toLowerCase());

function Form({ user, done }: { user: UserAccount; done(): void }) {
  const queries = useQueryClient();
  const toast = useToast();
  const [name, setName] = useState(user.name);
  const [phone, setPhone] = useState(normaliseMobile(user.phone));
  const [email, setEmail] = useState(user.email ?? '');
  const [problems, setProblems] = useState<{ name?: string; phone?: string; email?: string }>({});
  const [verifying, setVerifying] = useState<{ channel: ContactChannel; destination: string; resendAfter: number } | null>(null);

  const save = useMutation({
    mutationFn: () => api.profile.update({ name: name.trim(), phone: normaliseMobile(phone), email: email.trim() || undefined }),
    onSuccess: (saved) => {
      queries.setQueryData(keys.profile, saved);
      toast('Profile saved');
      done();
    },
  });
  const sendCode = useMutation({
    mutationFn: async (channel: ContactChannel) => {
      const destination = clean(channel, channel === 'MOBILE' ? phone : email);
      const sent = await api.profile.sendContactCode(channel, destination);
      return { channel, destination, resendAfter: sent.resendAfterSeconds };
    },
    onSuccess: setVerifying,
  });

  const submit = () => {
    const found = {
      name: name.trim() ? undefined : 'Enter your name',
      phone: contactProblem('MOBILE', phone) ?? undefined,
      email: email.trim() ? (contactProblem('EMAIL', email) ?? undefined) : undefined,
    };
    setProblems(found);
    if (!Object.values(found).some(Boolean)) save.mutate();
  };
  const server = fieldErrors(save.error);

  const verifyRow = (channel: ContactChannel, value: string, saved: string, verified: boolean) => {
    if (verified && clean(channel, value) === clean(channel, saved)) return <Text variant="small" color={colors.success}>Verified</Text>;
    if (contactProblem(channel, value)) return null;
    return (
      <Button
        title={channel === 'MOBILE' ? 'Verify this number by code' : 'Verify this email by code'}
        kind="text"
        busy={sendCode.isPending && sendCode.variables === channel}
        onPress={() => { save.reset(); sendCode.mutate(channel); }}
      />
    );
  };

  return (
    <Screen footer={<Button title="Save changes" busy={save.isPending} onPress={submit} />}>
      <Field label="Your name" value={name} onChangeText={setName} maxLength={120} autoComplete="name" error={problems.name ?? server.name} />
      <Field label="Mobile number (+91)" value={phone} onChangeText={setPhone} keyboardType="phone-pad" maxLength={16} error={problems.phone ?? server.phone} />
      {verifyRow('MOBILE', phone, user.phone, user.phoneVerified)}
      <Field label="Email" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" maxLength={254} error={problems.email ?? server.email} />
      {verifyRow('EMAIL', email, user.email ?? '', user.emailVerified)}
      <Text variant="small" color={colors.textMuted}>Keep at least one verified contact, so you can sign in again.</Text>
      {sendCode.error ? <Notice tone="stopped" text={errorMessage(sendCode.error)} /> : null}
      {save.error ? <Notice tone="stopped" text={errorMessage(save.error)} /> : null}
      {verifying ? (
        <Verify
          key={`${verifying.channel}:${verifying.destination}`}
          {...verifying}
          verified={(account) => {
            queries.setQueryData(keys.profile, account);
            setVerifying(null);
            toast('Verified');
          }}
        />
      ) : null}
    </Screen>
  );
}

function Verify({ channel, destination, resendAfter, verified }: { channel: ContactChannel; destination: string; resendAfter: number; verified(account: UserAccount): void }) {
  const [code, setCode] = useState('');
  const wait = useCountdown(resendAfter);
  const check = useMutation({ mutationFn: () => api.profile.verifyContactCode(channel, destination, code), onSuccess: verified });
  const resend = useMutation({ mutationFn: () => api.profile.sendContactCode(channel, destination), onSuccess: (sent) => wait.restart(sent.resendAfterSeconds) });
  const error = check.error ?? resend.error;
  return (
    <Card>
      <Text variant="title">Enter the code sent to {destination}</Text>
      <Field label="6-digit code" value={code} onChangeText={(t) => setCode(t.replace(/\D/g, '').slice(0, 6))} keyboardType="number-pad" autoComplete="one-time-code" maxLength={6} error={error ? errorMessage(error) : null} />
      <Button title="Verify" disabled={code.length !== 6} busy={check.isPending} onPress={() => check.mutate()} />
      <Button title={wait.left > 0 ? `Resend code in ${wait.left}s` : 'Resend code'} kind="text" disabled={wait.left > 0} busy={resend.isPending} onPress={() => resend.mutate()} />
    </Card>
  );
}
