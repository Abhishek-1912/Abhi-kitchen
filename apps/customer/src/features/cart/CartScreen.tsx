import { useCart, useCartChange, useQuote, type Cart, type CartLine } from '@abhikitchen/api-client';
import { Button, Card, colors, EmptyState, Field, Loading, Notice, QuantityStepper, space, Text, useConfirm } from '@abhikitchen/ui-native';
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { useCheckout, useDeliveryAddress } from '../../app/checkout';
import type { AppProps } from '../../app/types';
import { addressLine } from '../../components/AddressText';
import { BillCard } from '../../components/BillCard';
import { Picture } from '../../components/Picture';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { useToast } from '../../components/Toast';
import { cartStamp } from '../../lib/cartStamp';
import { rupees } from '../../lib/money';
import { api, errorMessage } from '../../services/api';

/** Screen 8. Every figure shown here comes from the server (PRD 5.4). */
export function CartScreen({ navigation }: AppProps<'Cart'>) {
  const cart = useCart(api);
  return (
    <QueryView query={cart}>
      {(data) =>
        data.items.length === 0 ? (
          <EmptyState title="Your cart is empty" message="Add something tasty from the menu." action="Browse the menu" onAction={() => navigation.replace('FoodList')} />
        ) : (
          <Filled cart={data} navigation={navigation} refresh={() => void cart.refetch()} refreshing={cart.isRefetching} />
        )
      }
    </QueryView>
  );
}

function Filled({ cart, navigation, refresh, refreshing }: { cart: Cart; navigation: AppProps<'Cart'>['navigation']; refresh(): void; refreshing: boolean }) {
  const { couponCode } = useCheckout();
  const { address, addresses } = useDeliveryAddress();
  const confirm = useConfirm();
  const clear = useCartChange(api, (client, _: void) => client.cart.clear());
  const quote = useQuote(api, { addressId: address?.deliverable ? address.id : undefined, couponCode: couponCode ?? undefined }, cartStamp(cart), !cart.hasProblems);
  const priced = quote.data && !quote.error && !quote.isPlaceholderData;
  const ready = !!priced && !cart.hasProblems && quote.data!.kitchenOpen;
  const needsAddress = !addresses.isPending && !address?.deliverable;

  const emptyCart = async () => {
    if (await confirm({ title: 'Empty your cart?', confirm: 'Empty cart', destructive: true })) clear.mutate();
  };

  return (
    <Screen
      refreshing={refreshing}
      onRefresh={refresh}
      footer={
        needsAddress ? (
          <Button title={address ? 'Choose a deliverable address' : 'Add a delivery address'} onPress={() => navigation.navigate('Addresses', { select: true })} />
        ) : (
          <Button title={priced ? `Checkout · ${rupees(quote.data!.total)}` : 'Checkout'} disabled={!ready} onPress={() => navigation.navigate('Checkout')} />
        )
      }
    >
      {address ? (
        <Card onPress={() => navigation.navigate('Addresses', { select: true })} label={`Delivering to ${addressLine(address)}. Change`}>
          <Text variant="label" color={colors.textMuted}>Delivering to {address.label ?? 'your address'}</Text>
          <Text numberOfLines={2}>{addressLine(address)}</Text>
          <Text variant="label" color={colors.primary}>Change</Text>
        </Card>
      ) : null}

      {cart.items.map((line) => <Line key={line.id} line={line} edit={() => navigation.navigate('FoodDetail', { id: line.foodItemId, lineId: line.id })} />)}

      <View style={styles.row}>
        <Button title="Add more dishes" kind="text" onPress={() => navigation.navigate('FoodList')} />
        <Button title="Empty cart" kind="text" busy={clear.isPending} onPress={() => void emptyCart()} />
      </View>

      <Coupon offers={() => navigation.navigate('Tabs', { screen: 'Offers' })} />

      {cart.hasProblems ? <Notice tone="stopped" text="Remove or change the dishes marked above before you check out." /> : null}
      {quote.error ? <Notice tone="stopped" text={errorMessage(quote.error)} /> : null}
      {priced && !quote.data!.kitchenOpen ? <Notice tone="active" text="The kitchen is not taking orders right now. Your cart is saved." /> : null}
      {priced ? <BillCard bill={quote.data!} couponCode={quote.data!.couponCode} /> : quote.isFetching ? <Loading label="Working out your bill…" /> : null}
    </Screen>
  );
}

function Line({ line, edit }: { line: CartLine; edit(): void }) {
  const change = useCartChange(api, (client, quantity: number) => client.cart.change(line.id, { quantity, addonIds: line.addons.map((a) => a.id) }));
  const remove = useCartChange(api, (client, _: void) => client.cart.remove(line.id));
  const failed = change.error ?? remove.error;
  const busy = change.isPending || remove.isPending;
  return (
    <Card>
      <View style={styles.top}>
        <Picture uri={line.imageUrl} name={line.name} style={styles.picture} />
        <View style={{ flex: 1, gap: space.xs }}>
          <Text variant="title">{line.name}</Text>
          {line.addons.map((a) => <Text key={a.id} variant="small" color={colors.textMuted}>+ {a.name} ({rupees(a.price)})</Text>)}
          <Text variant="small" color={colors.textMuted}>{rupees(line.unitPrice)} each</Text>
        </View>
        <Text variant="price">{rupees(line.lineTotal)}</Text>
      </View>
      {line.problem ? <Text variant="label" color={colors.error}>{line.problem}</Text> : null}
      {failed ? <Text variant="small" color={colors.error}>{errorMessage(failed)}</Text> : null}
      <View style={styles.row}>
        <View style={{ flexDirection: 'row' }}>
          <Button title="Edit" kind="text" accessibilityLabel={`Edit ${line.name}`} onPress={edit} />
          <Button title="Remove" kind="text" accessibilityLabel={`Remove ${line.name}`} busy={remove.isPending} disabled={busy} onPress={() => remove.mutate()} />
        </View>
        <QuantityStepper value={line.quantity} name={line.name} busy={busy || !line.orderable} onChange={(n) => change.mutate(n)} />
      </View>
    </Card>
  );
}

function Coupon({ offers }: { offers(): void }) {
  const { couponCode, applyCoupon } = useCheckout();
  const [code, setCode] = useState('');
  const toast = useToast();
  const check = useMutation({
    mutationFn: (entered: string) => api.coupons.validate(entered),
    onSuccess: (checked) => {
      applyCoupon(checked.code);
      setCode('');
      toast(`${checked.code} applied. You save ${rupees(checked.discount)}`);
    },
  });
  if (couponCode) {
    return (
      <Card>
        <View style={styles.row}>
          <Text variant="title">Coupon {couponCode} applied</Text>
          <Button title="Remove" kind="text" accessibilityLabel={`Remove coupon ${couponCode}`} onPress={() => applyCoupon(null)} />
        </View>
      </Card>
    );
  }
  return (
    <Card>
      <Field label="Coupon code" value={code} onChangeText={(t) => { setCode(t.toUpperCase()); check.reset(); }} autoCapitalize="characters" autoCorrect={false} maxLength={40} returnKeyType="done" onSubmitEditing={() => { if (code.trim() && !check.isPending) check.mutate(code.trim()); }} error={check.error ? errorMessage(check.error) : null} />
      <View style={styles.row}>
        <Button title="See offers" kind="text" onPress={offers} />
        <Button title="Apply" kind="secondary" compact disabled={!code.trim()} busy={check.isPending} onPress={() => check.mutate(code.trim())} />
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: space.sm, flexWrap: 'wrap' },
  top: { flexDirection: 'row', gap: space.sm },
  picture: { width: 56, height: 56 },
});
