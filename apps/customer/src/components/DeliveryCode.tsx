import { useDeliveryCode, type OrderStatus } from '@abhikitchen/api-client';
import { Card, colors, fonts, Text } from '@abhikitchen/ui-native';
import { isLive } from '../lib/orderStatus';
import { api } from '../services/api';

/** The code the customer reads out at the door (PRD 6.5). Shown only while the order is on its way. */
export function DeliveryCode({ orderId, status }: { orderId: string; status: OrderStatus }) {
  const wanted = isLive(status) && status !== 'PENDING_PAYMENT';
  const code = useDeliveryCode(api, orderId, wanted).data?.otp;
  if (!wanted || !code) return null;
  return (
    <Card style={{ backgroundColor: colors.inverse, borderColor: colors.inverse, alignItems: 'center' }}>
      <Text variant="label" color={colors.onInverse}>Delivery code</Text>
      <Text accessibilityLabel={`Delivery code ${code.split('').join(' ')}`} color={colors.onInverse} style={{ fontFamily: fonts.mono, fontSize: 34, lineHeight: 42, letterSpacing: 10 }}>{code}</Text>
      <Text variant="small" color={colors.onInverse} center>Share it only when your food is in front of you.</Text>
    </Card>
  );
}
