import { keys, useOrder, useReviewPages, type OrderDetail, type Payment } from '@abhikitchen/api-client';
import { Button, Card, colors, Field, Notice, PriceRow, space, Text, useConfirm } from '@abhikitchen/ui-native';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { StyleSheet, View } from 'react-native';
import type { AppProps } from '../../app/types';
import { AddressText } from '../../components/AddressText';
import { BillCard } from '../../components/BillCard';
import { DeliveryCode } from '../../components/DeliveryCode';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { StatusBadge } from '../../components/StatusBadge';
import { rupees } from '../../lib/money';
import { isLive, statusLabel } from '../../lib/orderStatus';
import { paymentSummary } from '../../lib/payment';
import { dateTime } from '../../lib/time';
import { useReorder } from '../../lib/useReorder';
import { api, errorMessage } from '../../services/api';

/** Screen 15. */
export function OrderDetailScreen({ route, navigation }: AppProps<'OrderDetail'>) {
  const order = useOrder(api, route.params.orderId);
  return (
    <Screen refreshing={order.isRefetching} onRefresh={() => void order.refetch()}>
      <QueryView query={order}>{(data) => <Details order={data} navigation={navigation} />}</QueryView>
    </Screen>
  );
}

function Details({ order, navigation }: { order: OrderDetail; navigation: AppProps<'OrderDetail'>['navigation'] }) {
  const reorder = useReorder();
  const live = isLive(order.status);
  return (
    <>
      <View style={styles.row}>
        <Text variant="headline">{order.orderNumber}</Text>
        <StatusBadge status={order.status} />
      </View>
      <Text variant="small" color={colors.textMuted}>Placed {dateTime(order.placedAt)}</Text>
      {order.reason ? <Notice tone="stopped" text={order.reason} /> : null}

      <DeliveryCode orderId={order.id} status={order.status} />
      {live ? <Button title="Track this order" onPress={() => navigation.navigate('Tracking', { orderId: order.id })} /> : null}
      {order.status === 'DELIVERED' ? <ReviewPrompt order={order} navigation={navigation} /> : null}

      <Card>
        <Text variant="section">Items</Text>
        {order.items.map((item, index) => (
          <View key={index} style={{ gap: 2 }}>
            <PriceRow label={`${item.quantity} × ${item.name}`} value={rupees(item.lineTotal)} />
            {item.addons.map((a, i) => <Text key={i} variant="small" color={colors.textMuted}>+ {a.name} ({rupees(a.price)})</Text>)}
          </View>
        ))}
        {order.instructions ? <Text variant="small" color={colors.textMuted}>Note: {order.instructions}</Text> : null}
      </Card>

      <BillCard bill={order} />

      <PaymentCard payment={order.payment} method={order.paymentMethod} />

      <Card>
        <Text variant="section">Delivered to</Text>
        {order.address.label ? <Text variant="title">{order.address.label}</Text> : null}
        <AddressText address={order.address} />
      </Card>

      <Card>
        <Text variant="section">Progress</Text>
        {order.history.map((step, index) => (
          <View key={index} style={styles.row}>
            <Text style={{ flex: 1 }}>{statusLabel(step.status)}</Text>
            <Text variant="small" color={colors.textMuted}>{dateTime(step.at)}</Text>
          </View>
        ))}
      </Card>

      <Button title="Reorder these items" kind="secondary" busy={reorder.isPending} onPress={() => reorder.mutate(order.id)} />
      {order.canCancel ? <Cancel orderId={order.id} /> : null}
    </>
  );
}

function PaymentCard({ payment, method }: { payment: Payment | null; method: OrderDetail['paymentMethod'] }) {
  const summary = paymentSummary(method, payment);
  return (
    <Card>
      <Text variant="section">Payment</Text>
      <Text variant="title">{summary.method}</Text>
      <Text color={colors.textMuted}>{summary.state}</Text>
    </Card>
  );
}

function ReviewPrompt({ order, navigation }: { order: OrderDetail; navigation: AppProps<'OrderDetail'>['navigation'] }) {
  const reviews = useReviewPages(api);
  const mine = reviews.data?.pages.flatMap((p) => p.items).find((r) => r.orderId === order.id);
  // The server does not mark an order as reviewed, so look through the customer's own reviews for it.
  useEffect(() => {
    if (!mine && reviews.hasNextPage && !reviews.isFetching) void reviews.fetchNextPage();
  }, [mine, reviews]);
  if (!reviews.data || (!mine && reviews.hasNextPage)) return null;
  if (!mine) return <Button title="Rate and review" onPress={() => navigation.navigate('Review', { orderId: order.id, orderNumber: order.orderNumber })} />;
  return (
    <Card>
      <Text variant="section">Your review</Text>
      <Text color={colors.accent} accessibilityLabel={`${mine.rating} out of 5 stars`}>{'★'.repeat(mine.rating)}{'☆'.repeat(5 - mine.rating)}</Text>
      {mine.comment ? <Text>{mine.comment}</Text> : null}
    </Card>
  );
}

function Cancel({ orderId }: { orderId: string }) {
  const queries = useQueryClient();
  const confirm = useConfirm();
  const [reason, setReason] = useState('');
  const cancel = useMutation({
    mutationFn: () => api.orders.cancel(orderId, reason.trim() || undefined),
    onSuccess: (order) => {
      queries.setQueryData(keys.order(orderId), order);
      void queries.invalidateQueries({ queryKey: keys.orders });
    },
    onError: () => queries.invalidateQueries({ queryKey: keys.order(orderId) }),
  });
  const ask = async () => {
    if (await confirm({ title: 'Cancel this order?', message: 'This cannot be undone.', confirm: 'Cancel order', cancel: 'Keep order', destructive: true })) cancel.mutate();
  };
  return (
    <Card>
      <Text variant="section">Need to cancel?</Text>
      <Text variant="small" color={colors.textMuted}>You can cancel until the kitchen accepts the order.</Text>
      <Field label="Reason (optional)" value={reason} onChangeText={setReason} maxLength={500} />
      {cancel.error ? <Text variant="small" color={colors.error}>{errorMessage(cancel.error)}</Text> : null}
      <Button title="Cancel order" kind="danger" busy={cancel.isPending} onPress={() => void ask()} />
    </Card>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: space.sm },
});
