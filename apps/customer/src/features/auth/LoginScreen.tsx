import type { ContactChannel } from '@abhikitchen/api-client';
import { Button, Chip, colors, Field, space, Text } from '@abhikitchen/ui-native';
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { View } from 'react-native';
import type { AuthProps } from '../../app/types';
import { Screen } from '../../components/Screen';
import { contactProblem, normaliseMobile } from '../../lib/contact';
import { api, errorMessage } from '../../services/api';

/** Screen 2: one door for new and returning customers; the server tells them apart after the code. */
export function LoginScreen({ navigation }: AuthProps<'Login'>) {
  const [channel, setChannel] = useState<ContactChannel>('MOBILE');
  const [value, setValue] = useState('');
  const [problem, setProblem] = useState<string | null>(null);
  const send = useMutation({
    mutationFn: (destination: string) => api.auth.sendOtp(channel, destination),
    onSuccess: (sent, destination) =>
      navigation.navigate('Otp', { channel, destination, resendAfterSeconds: sent.resendAfterSeconds }),
  });
  const submit = () => {
    const found = contactProblem(channel, value);
    setProblem(found);
    if (!found) send.mutate(channel === 'MOBILE' ? normaliseMobile(value) : value.trim().toLowerCase());
  };
  const choose = (next: ContactChannel) => {
    setChannel(next);
    setValue('');
    setProblem(null);
    send.reset();
  };
  const mobile = channel === 'MOBILE';

  return (
    <Screen footer={<Button title="Send code" busy={send.isPending} onPress={submit} />}>
      <Text variant="display">Welcome to Abhi Kitchen</Text>
      <Text color={colors.textMuted}>Sign in or create your account with a one-time code.</Text>
      <View style={{ flexDirection: 'row', gap: space.sm }}>
        <Chip label="Mobile number" selected={mobile} onPress={() => choose('MOBILE')} />
        <Chip label="Email" selected={!mobile} onPress={() => choose('EMAIL')} />
      </View>
      <Field
        key={channel}
        label={mobile ? 'Mobile number (+91)' : 'Email address'}
        value={value}
        onChangeText={setValue}
        keyboardType={mobile ? 'phone-pad' : 'email-address'}
        autoCapitalize="none"
        autoCorrect={false}
        autoComplete={mobile ? 'tel' : 'email'}
        maxLength={mobile ? 16 : 254}
        returnKeyType="send"
        onSubmitEditing={submit}
        error={problem ?? (send.error ? errorMessage(send.error) : null)}
      />
    </Screen>
  );
}
