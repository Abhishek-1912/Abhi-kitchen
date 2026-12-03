import { useCart, useQuote } from '@abhikitchen/api-client';
import { Button, Card, colors, Field, Loading, Notice, PriceRow, Text } from '@abhikitchen/ui-native';
import { useCheckout, useDeliveryAddress } from '../../app/checkout';
import type { AppProps } from '../../app/types';
import { addressLine } from '../../components/AddressText';
import { BillCard } from '../../components/BillCard';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { cartStamp } from '../../lib/cartStamp';
import { rupees } from '../../lib/money';
import { api, errorMessage } from '../../services/api';

/** Screen 10: everything PRD 5.6 asks to be shown before confirming. */
export function CheckoutScreen({ navigation }: AppProps<'Checkout'>) {
  const cart = useCart(api);
  const { address } = useDeliveryAddress();
  const { couponCode, instructions, setInstructions } = useCheckout();
  const quote = useQuote(
    api,
    { addressId: address?.id, couponCode: couponCode ?? undefined },
    cartStamp(cart.data),
    !!address && !!cart.data?.items.length,
  );
  const priced = quote.data && !quote.error && !quote.isPlaceholderData;
  const ready = !!priced && !!address?.deliverable && !cart.data?.hasProblems && quote.data!.kitchenOpen;

  return (
    <Screen
      refreshing={quote.isRefetching}
      onRefresh={() => void quote.refetch()}
      footer={<Button title={priced ? `Continue to payment · ${rupees(quote.data!.total)}` : 'Continue to payment'} disabled={!ready} onPress={() => navigation.navigate('Payment')} />}
    >
      <Card onPress={() => navigation.navigate('Addresses', { select: true })} label="Change delivery address">
        <Text variant="section">Deliver to</Text>
        {address ? (
          <>
            <Text variant="title">{address.label ?? 'Address'}</Text>
            <Text color={colors.textMuted}>{addressLine(address)}</Text>
          </>
        ) : (
          <Text color={colors.textMuted}>No address chosen yet.</Text>
        )}
        <Text variant="label" color={colors.primary}>{address ? 'Change' : 'Choose an address'}</Text>
      </Card>

      <QueryView query={cart}>
        {(data) => (
          <Card>
            <Text variant="section">Your food</Text>
            {data.items.map((line) => (
              <PriceRow key={line.id} label={`${line.quantity} × ${line.name}${line.addons.length ? ` (${line.addons.map((a) => a.name).join(', ')})` : ''}`} value={rupees(line.lineTotal)} />
            ))}
          </Card>
        )}
      </QueryView>

      <Field label="Instructions for the kitchen or delivery (optional)" value={instructions} onChangeText={setInstructions} multiline maxLength={500} />

      {quote.error ? <Notice tone="stopped" text={errorMessage(quote.error)} /> : null}
      {cart.data?.hasProblems ? <Notice tone="stopped" text="Something in your cart can no longer be ordered. Go back to the cart to fix it." /> : null}
      {priced && !quote.data!.kitchenOpen ? <Notice tone="active" text="The kitchen is not taking orders right now." /> : null}
      {priced ? <BillCard bill={quote.data!} couponCode={quote.data!.couponCode} /> : quote.isFetching ? <Loading label="Working out your bill…" /> : null}
      {priced && quote.data!.avgPrepTimeMin ? <Text variant="small" color={colors.textMuted}>Preparation usually takes about {quote.data!.avgPrepTimeMin} minutes, plus travel.</Text> : null}
    </Screen>
  );
}
