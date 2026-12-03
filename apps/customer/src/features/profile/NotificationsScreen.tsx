import { keys, useNotificationPages, type Notification } from '@abhikitchen/api-client';
import { Card, colors, EmptyState, space, Text } from '@abhikitchen/ui-native';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { StyleSheet, View } from 'react-native';
import type { AppProps } from '../../app/types';
import { PagedList } from '../../components/PagedList';
import { dateTime } from '../../lib/time';
import { api } from '../../services/api';

/** The customer's list of order updates (PRD 5.9). Phone push is not set up yet. */
export function NotificationsScreen({ navigation }: AppProps<'Notifications'>) {
  const list = useNotificationPages(api);
  const queries = useQueryClient();
  const read = useMutation({
    mutationFn: (id: string) => api.notifications.markRead(id),
    onSuccess: () => queries.invalidateQueries({ queryKey: keys.notifications }),
  });
  const open = (n: Notification) => {
    if (!n.read) read.mutate(n.id);
    if (n.orderId) navigation.navigate('OrderDetail', { orderId: n.orderId });
  };
  return (
    <View style={{ flex: 1, backgroundColor: colors.background }}>
      <PagedList
        query={list}
        empty={<EmptyState title="No notifications yet" message="Order updates appear here." />}
        render={(n) => (
          <Card onPress={() => open(n)} label={`${n.read ? '' : 'Unread. '}${n.title}. ${n.message}`} style={!n.read && styles.unread}>
            <Text variant="title">{n.title}</Text>
            <Text>{n.message}</Text>
            <Text variant="small" color={colors.textMuted}>{dateTime(n.createdAt)}</Text>
          </Card>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  unread: { borderColor: colors.primary, borderLeftWidth: 4, paddingLeft: space.md - 3 },
});
