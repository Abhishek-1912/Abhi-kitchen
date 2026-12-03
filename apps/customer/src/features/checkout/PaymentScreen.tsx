import { ApiError, keys, useCart, useQuote, type PaymentMethod, type PlaceOrder } from '@abhikitchen/api-client';
import { Button, Card, colors, Notice, space, Text } from '@abhikitchen/ui-native';
import Ionicons from '@expo/vector-icons/Ionicons';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { useCheckout, useDeliveryAddress } from '../../app/checkout';
import type { AppProps } from '../../app/types';
import { BillCard } from '../../components/BillCard';
import { Screen } from '../../components/Screen';
import { cartStamp } from '../../lib/cartStamp';
import { rupees } from '../../lib/money';
import { api, errorMessage } from '../../services/api';

const METHODS: { method: PaymentMethod; title: string; detail: string }[] = [
  { method: 'UPI', title: 'UPI', detail: 'GPay, PhonePe, Paytm and others' },
  { method: 'CARD', title: 'Credit or debit card', detail: 'Visa, Mastercard, RuPay' },
  { method: 'COD', title: 'Cash on delivery', detail: 'Pay the delivery partner at your door' },
];

interface Attempt {
  input: PlaceOrder;
  key: string;
}

const unanswered = (error: unknown) => error instanceof ApiError && (error.status === 0 || error.status >= 500);

/** Screen 11. The server says which methods can be used; online payment is not connected yet. */
export function PaymentScreen({ navigation }: AppProps<'Payment'>) {
  const queries = useQueryClient();
  const cart = useCart(api);
  const { address } = useDeliveryAddress();
  const { couponCode, instructions, keys: checkoutKeys, reset } = useCheckout();
  const quote = useQuote(api, { addressId: address?.id, couponCode: couponCode ?? undefined }, cartStamp(cart.data), !!address && !!cart.data?.items.length);
  const allowed = quote.data?.paymentMethods ?? [];
  const [method, setMethod] = useState<PaymentMethod>('COD');
  // An order that was sent but never answered may exist. It is repeated unchanged, with the same key.
  const [unsure, setUnsure] = useState<Attempt | null>(null);

  const place = useMutation({
    mutationFn: (attempt: Attempt) => api.orders.place(attempt.input, attempt.key),
    onSuccess: (order) => {
      queries.setQueryData(keys.order(order.id), order);
      navigation.reset({ index: 1, routes: [{ name: 'Tabs' }, { name: 'OrderConfirmation', params: { orderId: order.id } }] });
      reset();
      void queries.invalidateQueries({ queryKey: keys.cart });
      void queries.invalidateQueries({ queryKey: keys.orders });
      void queries.invalidateQueries({ queryKey: keys.offers });
    },
    onError: (error, attempt) => {
      setUnsure(unanswered(error) ? attempt : null);
      if (!unanswered(error)) void queries.invalidateQueries({ queryKey: keys.cart });
    },
  });

  const priced = quote.data && !quote.error && !quote.isPlaceholderData;
  const ready = !!unsure || (!!priced && !!address?.deliverable && quote.data!.kitchenOpen && allowed.includes(method));

  const submit = () => {
    if (unsure) return place.mutate(unsure);
    const input: PlaceOrder = {
      addressId: address!.id,
      paymentMethod: method,
      couponCode: couponCode ?? undefined,
      instructions: instructions.trim() || undefined,
    };
    place.mutate({ input, key: checkoutKeys.keyFor(JSON.stringify([input, cartStamp(cart.data)])) });
  };

  return (
    <Screen
      footer={
        <>
          {place.error ? <Notice tone="stopped" text={errorMessage(place.error)} /> : null}
          {unsure ? <Text variant="small" color={colors.textMuted}>We could not confirm your order. Trying again will not order it twice.</Text> : null}
          <Button
            title={unsure ? 'Try again' : priced ? `Place order · ${rupees(quote.data!.total)}` : 'Place order'}
            busy={place.isPending}
            disabled={!ready}
            onPress={submit}
          />
        </>
      }
    >
      <Text variant="section">Choose how to pay</Text>
      {METHODS.map((option) => {
        const usable = allowed.includes(option.method);
        const on = usable && method === option.method;
        return (
          <Pressable key={option.method} accessibilityRole="radio" accessibilityLabel={`${option.title}. ${usable ? option.detail : 'Not available yet'}`} accessibilityState={{ checked: on, disabled: !usable }} disabled={!usable} onPress={() => setMethod(option.method)}>
            <Card style={[styles.option, on && { borderColor: colors.primary, borderWidth: 2 }, !usable && { opacity: 0.55 }]}>
              <Ionicons name={on ? 'radio-button-on' : 'radio-button-off'} size={22} color={on ? colors.primary : colors.outlineStrong} />
              <View style={{ flex: 1 }}>
                <Text variant="title">{option.title}</Text>
                <Text variant="small" color={colors.textMuted}>{usable ? option.detail : 'Not available yet'}</Text>
              </View>
            </Card>
          </Pressable>
        );
      })}
      {quote.error ? <Notice tone="stopped" text={errorMessage(quote.error)} /> : null}
      {priced ? <BillCard bill={quote.data!} couponCode={quote.data!.couponCode} /> : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  option: { flexDirection: 'row', alignItems: 'center', gap: space.md },
});
