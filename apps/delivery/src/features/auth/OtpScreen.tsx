import { ApiError } from '@abhikitchen/api-client';
import { Button, colors, Field, fonts, Screen, Text } from '@abhikitchen/ui-native';
import { useMutation } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import type { AuthProps } from '../../app/types';
import { api, errorMessage, session } from '../../services/api';

function useCountdown(seconds: number) {
  const [endsAt, setEndsAt] = useState(() => Date.now() + seconds * 1000);
  const [now, setNow] = useState(Date.now);
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 500);
    return () => clearInterval(timer);
  }, []);
  return { left: Math.max(0, Math.ceil((endsAt - now) / 1000)), restart: (next: number) => setEndsAt(Date.now() + next * 1000) };
}

export function OtpScreen({ route }: AuthProps<'Otp'>) {
  const { phone, resendAfterSeconds } = route.params;
  const [code, setCode] = useState('');
  const resendIn = useCountdown(resendAfterSeconds);
  const verify = useMutation({
    mutationFn: async (entered: string) => {
      const result = await api.auth.verifyOtp('MOBILE', phone, entered);
      if (result.accessToken && result.refreshToken && result.user?.role === 'DELIVERY_PARTNER') {
        await session.start({ accessToken: result.accessToken, refreshToken: result.refreshToken });
        return;
      }
      // A customer's or an unknown number has no place in this app, so nothing is kept.
      if (result.refreshToken) await api.auth.logout(result.refreshToken).catch(() => {});
      throw new ApiError(403, 'NOT_A_PARTNER', 'This number is not a delivery partner account. Please contact the kitchen.');
    },
  });
  const resend = useMutation({
    mutationFn: () => api.auth.sendOtp('MOBILE', phone),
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
      <Text color={colors.textMuted}>We sent a 6-digit code to +91 {phone}.</Text>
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
        autoFocus
        maxLength={6}
        style={{ fontFamily: fonts.mono, fontSize: 24, letterSpacing: 8 }}
        error={verify.error ? errorMessage(verify.error) : resend.error ? errorMessage(resend.error) : null}
      />
      <Button title={resendIn.left > 0 ? `Resend code in ${resendIn.left}s` : 'Resend code'} kind="text" busy={resend.isPending} disabled={resendIn.left > 0} onPress={() => resend.mutate()} />
    </Screen>
  );
}
