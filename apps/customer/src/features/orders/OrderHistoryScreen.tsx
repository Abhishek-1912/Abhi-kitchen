import { useOrderPages, type OrderGroup, type OrderSummary } from '@abhikitchen/api-client';
import { Button, Card, Chip, colors, EmptyState, space, Text } from '@abhikitchen/ui-native';
import { useNavigation } from '@react-navigation/native';
import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { CartBar } from '../../components/CartBar';
import { PagedList } from '../../components/PagedList';
import { StatusBadge } from '../../components/StatusBadge';
import { rupees } from '../../lib/money';
import { isLive } from '../../lib/orderStatus';
import { dateTime } from '../../lib/time';
import { useReorder } from '../../lib/useReorder';
import { api } from '../../services/api';

const GROUPS: { group: OrderGroup; label: string; empty: string }[] = [
  { group: 'active', label: 'Active', empty: 'Nothing is on its way right now.' },
  { group: 'completed', label: 'Completed', empty: 'Delivered orders appear here.' },
  { group: 'cancelled', label: 'Cancelled', empty: 'No cancelled orders.' },
];

/** Screen 14. */
export function OrderHistoryScreen() {
  const [group, setGroup] = useState<OrderGroup>('active');
  const orders = useOrderPages(api, group);
  return (
    <View style={styles.screen}>
      <View style={styles.tabs}>
        {GROUPS.map((g) => <Chip key={g.group} label={g.label} selected={g.group === group} onPress={() => setGroup(g.group)} />)}
      </View>
      <View style={{ flex: 1 }}>
        <PagedList
          key={group}
          query={orders}
          render={(order) => <Row order={order} />}
          empty={<EmptyState title="No orders here" message={GROUPS.find((g) => g.group === group)!.empty} />}
        />
      </View>
      <CartBar />
    </View>
  );
}

function Row({ order }: { order: OrderSummary }) {
  const navigation = useNavigation();
  const reorder = useReorder();
  const live = isLive(order.status);
  return (
    <Card>
      <View style={styles.row}>
        <Text variant="price">{order.orderNumber}</Text>
        <StatusBadge status={order.status} />
      </View>
      <Text variant="small" color={colors.textMuted}>{dateTime(order.placedAt)}</Text>
      <Text numberOfLines={3}>{order.items.join(', ')}</Text>
      <Text variant="price">{rupees(order.total)}</Text>
      <View style={styles.actions}>
        <Button title="Details" kind="secondary" compact accessibilityLabel={`Details of ${order.orderNumber}`} onPress={() => navigation.navigate('OrderDetail', { orderId: order.id })} />
        {live ? (
          <Button title="Track" compact accessibilityLabel={`Track ${order.orderNumber}`} onPress={() => navigation.navigate('Tracking', { orderId: order.id })} />
        ) : (
          <Button title="Reorder" compact busy={reorder.isPending} accessibilityLabel={`Reorder ${order.orderNumber}`} onPress={() => reorder.mutate(order.id)} />
        )}
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background },
  tabs: { flexDirection: 'row', gap: space.sm, padding: space.md, paddingBottom: 0 },
  row: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: space.sm },
  actions: { flexDirection: 'row', gap: space.sm },
});
