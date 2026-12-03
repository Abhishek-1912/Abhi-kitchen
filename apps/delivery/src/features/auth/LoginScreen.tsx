import { contactProblem, normaliseMobile } from '@abhikitchen/api-client';
import { Button, colors, Field, Screen, Text } from '@abhikitchen/ui-native';
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import type { AuthProps } from '../../app/types';
import { api, errorMessage } from '../../services/api';

/** Screen 1: partners sign in with their mobile number (PRD 6.1). The kitchen creates the account. */
export function LoginScreen({ navigation }: AuthProps<'Login'>) {
  const [value, setValue] = useState('');
  const [problem, setProblem] = useState<string | null>(null);
  const send = useMutation({
    mutationFn: (phone: string) => api.auth.sendOtp('MOBILE', phone),
    onSuccess: (sent, phone) => navigation.navigate('Otp', { phone, resendAfterSeconds: sent.resendAfterSeconds }),
  });
  const submit = () => {
    const found = contactProblem('MOBILE', value);
    setProblem(found);
    if (!found && !send.isPending) send.mutate(normaliseMobile(value));
  };

  return (
    <Screen footer={<Button title="Send code" busy={send.isPending} onPress={submit} />}>
      <Text variant="display">Partner sign in</Text>
      <Text color={colors.textMuted}>Use the mobile number the kitchen registered for you.</Text>
      <Field
        label="Mobile number (+91)"
        value={value}
        onChangeText={(text) => {
          setValue(text);
          setProblem(null);
          send.reset();
        }}
        keyboardType="phone-pad"
        autoComplete="tel"
        maxLength={16}
        returnKeyType="send"
        onSubmitEditing={submit}
        error={problem ?? (send.error ? errorMessage(send.error) : null)}
      />
    </Screen>
  );
}
