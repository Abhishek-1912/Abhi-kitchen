import { Button, colors, Field, fonts, Text } from '@abhikitchen/ui-native';
import { useMutation } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import type { AuthProps } from '../../app/types';
import { Screen } from '../../components/Screen';
import { api, errorMessage, session } from '../../services/api';

export function useCountdown(seconds: number) {
  const [endsAt, setEndsAt] = useState(() => Date.now() + seconds * 1000);
  const [now, setNow] = useState(Date.now);
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 500);
    return () => clearInterval(timer);
  }, []);
  return { left: Math.max(0, Math.ceil((endsAt - now) / 1000)), restart: (next: number) => setEndsAt(Date.now() + next * 1000) };
}

/** Screen 3. */
export function OtpScreen({ route, navigation }: AuthProps<'Otp'>) {
  const { channel, destination, resendAfterSeconds } = route.params;
  const [code, setCode] = useState('');
  const resendIn = useCountdown(resendAfterSeconds);
  const verify = useMutation({
    mutationFn: async (entered: string) => {
      const result = await api.auth.verifyOtp(channel, destination, entered);
      if (result.accessToken && result.refreshToken) {
        await session.start({ accessToken: result.accessToken, refreshToken: result.refreshToken });
      }
      return result;
    },
    onSuccess: (result) => {
      if (result.registrationToken) navigation.replace('Register', { channel, destination, registrationToken: result.registrationToken });
    },
  });
  const resend = useMutation({
    mutationFn: () => api.auth.sendOtp(channel, destination),
    onSuccess: (sent) => {
      resendIn.restart(sent.resendAfterSeconds);
      setCode('');
      verify.reset();
    },
  });
  const submit = (entered: string) => {
    if (/^\d{6}$/.test(entered) && !verify.isPending) verify.mutate(entered);
  };

  return (
    <Screen footer={<Button title="Verify" busy={verify.isPending} disabled={code.length !== 6} onPress={() => submit(code)} />}>
      <Text variant="headline">Enter the code</Text>
      <Text color={colors.textMuted}>We sent a 6-digit code to {channel === 'MOBILE' ? `+91 ${destination}` : destination}.</Text>
      <Field
        label="6-digit code"
        value={code}
        onChangeText={(text) => {
          const digits = text.replace(/\D/g, '').slice(0, 6);
          setCode(digits);
          if (digits.length === 6) submit(digits);
        }}
        keyboardType="number-pad"
        autoComplete="one-time-code"
        textContentType="oneTimeCode"
        autoFocus
        maxLength={6}
        style={{ fontFamily: fonts.mono, fontSize: 24, letterSpacing: 8 }}
        error={verify.error ? errorMessage(verify.error) : resend.error ? errorMessage(resend.error) : null}
      />
      <Button
        title={resendIn.left > 0 ? `Resend code in ${resendIn.left}s` : 'Resend code'}
        kind="text"
        busy={resend.isPending}
        disabled={resendIn.left > 0}
        onPress={() => resend.mutate()}
      />
    </Screen>
  );
}
