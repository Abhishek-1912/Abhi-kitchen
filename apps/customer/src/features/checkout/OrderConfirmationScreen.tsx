import { useOrder } from '@abhikitchen/api-client';
import { Button, Card, colors, PriceRow, space, Text } from '@abhikitchen/ui-native';
import Ionicons from '@expo/vector-icons/Ionicons';
import { View } from 'react-native';
import type { AppProps } from '../../app/types';
import { DeliveryCode } from '../../components/DeliveryCode';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { rupees } from '../../lib/money';
import { api } from '../../services/api';

/** Screen 12. */
export function OrderConfirmationScreen({ route, navigation }: AppProps<'OrderConfirmation'>) {
  const { orderId } = route.params;
  const order = useOrder(api, orderId);
  return (
    <Screen
      footer={
        <>
          <Button title="Track my order" onPress={() => navigation.navigate('Tracking', { orderId })} />
          <Button title="View order details" kind="secondary" onPress={() => navigation.navigate('OrderDetail', { orderId })} />
          <Button title="Back to home" kind="text" onPress={() => navigation.popToTop()} />
        </>
      }
    >
      <QueryView query={order}>
        {(data) => (
          <>
            <View style={{ alignItems: 'center', gap: space.sm }}>
              <Ionicons name="checkmark-circle" size={72} color={colors.success} />
              <Text variant="display" center>Order placed</Text>
              <Text color={colors.textMuted} center>The kitchen has your order {data.orderNumber}.</Text>
            </View>
            <Card>
              <PriceRow label={data.paymentMethod === 'COD' ? 'To pay at your door' : 'Total'} value={rupees(data.total)} strong />
            </Card>
            <DeliveryCode orderId={data.id} status={data.status} />
          </>
        )}
      </QueryView>
    </Screen>
  );
}
