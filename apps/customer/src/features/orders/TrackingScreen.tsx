import { keys, useOrder, useTracking, type Tracking, type TrackingUpdate } from '@abhikitchen/api-client';
import { createTrackingClient, watchOrder } from '@abhikitchen/realtime';
import { Button, Card, colors, Notice, space, Text } from '@abhikitchen/ui-native';
import Ionicons from '@expo/vector-icons/Ionicons';
import { useIsFocused } from '@react-navigation/native';
import { useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { Linking, StyleSheet, View } from 'react-native';
import type { AppProps } from '../../app/types';
import { DeliveryCode } from '../../components/DeliveryCode';
import { mapsAvailable, PinMap, type Pin } from '../../components/PinMap';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { StatusBadge } from '../../components/StatusBadge';
import { isLive, trackingSteps } from '../../lib/orderStatus';
import { dateTime } from '../../lib/time';
import { api, session } from '../../services/api';

/** Pushed updates while the screen is open; the connection is only held while it is on screen. */
function useLiveOrder(orderId: string, wanted: boolean) {
  const queries = useQueryClient();
  const focused = useIsFocused();
  const [live, setLive] = useState(false);
  useEffect(() => {
    if (!wanted || !focused) return;
    const apply = (update: TrackingUpdate) => {
      if (update.type === 'LOCATION' && update.location) {
        queries.setQueryData<Tracking>(keys.tracking(orderId), (old) => old && { ...old, location: update.location });
      } else {
        void queries.invalidateQueries({ queryKey: keys.tracking(orderId) });
        void queries.invalidateQueries({ queryKey: keys.orders });
        void queries.invalidateQueries({ queryKey: keys.notifications });
      }
    };
    const stop = watchOrder(createTrackingClient(api.baseUrl, session.getAccessToken), orderId, {
      onUpdate: apply,
      onLive: (now) => {
        setLive(now);
        // Anything sent while the connection was down is picked up by asking once.
        if (now) void queries.invalidateQueries({ queryKey: keys.tracking(orderId) });
      },
    });
    return () => {
      stop();
      setLive(false);
    };
  }, [orderId, wanted, focused, queries]);
  return live;
}

/** Screen 13. */
export function TrackingScreen({ route, navigation }: AppProps<'Tracking'>) {
  const { orderId } = route.params;
  const order = useOrder(api, orderId);
  const moving = !order.data || isLive(order.data.status);
  const live = useLiveOrder(orderId, moving);
  const tracking = useTracking(api, orderId, moving ? (live ? 30_000 : 10_000) : false);
  const status = tracking.data?.orderStatus ?? order.data?.status;

  return (
    <Screen
      refreshing={tracking.isRefetching && !tracking.data}
      onRefresh={() => {
        void tracking.refetch();
        void order.refetch();
      }}
      footer={<Button title="Order details" kind="secondary" onPress={() => navigation.navigate('OrderDetail', { orderId })} />}
    >
      <QueryView query={tracking}>
        {(data) => {
          const current = status!;
          const pins: Pin[] = [
            ...(data.pickup ? [{ id: 'kitchen' as const, ...data.pickup, title: 'Abhi Kitchen' }] : []),
            ...(data.destination ? [{ id: 'home' as const, ...data.destination, title: 'Your address' }] : []),
            ...(data.location ? [{ id: 'rider' as const, latitude: data.location.latitude, longitude: data.location.longitude, title: data.rider?.name ?? 'Delivery partner' }] : []),
          ];
          return (
            <>
              <View style={styles.row}>
                <Text variant="headline">{order.data?.orderNumber ?? 'Your order'}</Text>
                <StatusBadge status={current} />
              </View>
              {isLive(current) ? (
                <Text variant="small" color={colors.textMuted} accessibilityLiveRegion="polite">{live ? 'Updating live' : 'Checking for updates every few seconds'}</Text>
              ) : null}
              {order.data?.reason ? <Notice tone="stopped" text={order.data.reason} /> : null}

              {isLive(current) ? <PinMap pins={pins} height={260} /> : null}
              {isLive(current) && data.location ? (
                <Card>
                  <Text variant="small" color={colors.textMuted}>Delivery partner’s position as of {dateTime(data.location.recordedAt)}</Text>
                  {!mapsAvailable ? (
                    <Button title="Open in maps" kind="text" onPress={() => void Linking.openURL(`https://www.google.com/maps/search/?api=1&query=${data.location!.latitude},${data.location!.longitude}`)} />
                  ) : null}
                </Card>
              ) : null}

              <DeliveryCode orderId={orderId} status={current} />

              {data.rider && isLive(current) ? (
                <Card>
                  <Text variant="label" color={colors.textMuted}>Your delivery partner</Text>
                  <Text variant="title">{data.rider.name}</Text>
                  <Button title={`Call ${data.rider.phone}`} kind="secondary" compact onPress={() => void Linking.openURL(`tel:${data.rider!.phone}`)} />
                </Card>
              ) : null}

              {isLive(current) || current === 'DELIVERED' ? (
                <Card>
                  {trackingSteps(current).map((step) => (
                    <View key={step.status} style={styles.step} accessible accessibilityLabel={`${step.label}: ${step.state === 'done' ? 'done' : step.state === 'current' ? 'now' : 'not yet'}`}>
                      <Ionicons name={step.state === 'done' ? 'checkmark-circle' : step.state === 'current' ? 'radio-button-on' : 'ellipse-outline'} size={22} color={step.state === 'done' ? colors.success : step.state === 'current' ? colors.primary : colors.outlineStrong} />
                      <Text variant={step.state === 'current' ? 'title' : 'body'} color={step.state === 'todo' ? colors.textMuted : colors.text}>{step.label}</Text>
                    </View>
                  ))}
                </Card>
              ) : null}
            </>
          );
        }}
      </QueryView>
    </Screen>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: space.sm },
  step: { flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 36 },
});
