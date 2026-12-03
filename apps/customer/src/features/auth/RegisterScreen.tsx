import { Button, colors, Field, Text } from '@abhikitchen/ui-native';
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import type { AuthProps } from '../../app/types';
import { Screen } from '../../components/Screen';
import { contactProblem, normaliseMobile } from '../../lib/contact';
import { api, errorMessage, fieldErrors, session } from '../../services/api';

/** First sign-in with this contact: a name, and a mobile number if the code went to email. */
export function RegisterScreen({ route }: AuthProps<'Register'>) {
  const { channel, destination, registrationToken } = route.params;
  const byEmail = channel === 'EMAIL';
  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [problems, setProblems] = useState<{ name?: string; phone?: string; email?: string }>({});
  const register = useMutation({
    mutationFn: async () => {
      const result = await api.auth.register({
        registrationToken,
        name: name.trim(),
        phone: byEmail ? normaliseMobile(phone) : undefined,
        email: !byEmail && email.trim() ? email.trim() : undefined,
      });
      await session.start({ accessToken: result.accessToken!, refreshToken: result.refreshToken! });
    },
  });
  const submit = () => {
    const found = {
      name: name.trim() ? undefined : 'Enter your name',
      phone: byEmail ? (contactProblem('MOBILE', phone) ?? undefined) : undefined,
      email: !byEmail && email.trim() ? (contactProblem('EMAIL', email) ?? undefined) : undefined,
    };
    setProblems(found);
    if (!Object.values(found).some(Boolean)) register.mutate();
  };
  const server = fieldErrors(register.error);

  return (
    <Screen footer={<Button title="Create account" busy={register.isPending} onPress={submit} />}>
      <Text variant="headline">Create your account</Text>
      <Text color={colors.textMuted}>{destination} is verified.</Text>
      <Field label="Your name" value={name} onChangeText={setName} autoComplete="name" maxLength={120} error={problems.name ?? server.name} />
      {byEmail ? (
        <Field label="Mobile number (+91)" value={phone} onChangeText={setPhone} keyboardType="phone-pad" autoComplete="tel" maxLength={16} error={problems.phone ?? server.phone} />
      ) : (
        <Field label="Email (optional)" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" autoComplete="email" maxLength={254} error={problems.email ?? server.email} />
      )}
      {register.error ? <Text color={colors.error} accessibilityLiveRegion="polite">{errorMessage(register.error)}</Text> : null}
    </Screen>
  );
}
