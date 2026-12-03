import { dateTime, rupees, usePastDeliveries } from '@abhikitchen/api-client';
import { Badge, Card, colors, EmptyState, PagedList, space, Text } from '@abhikitchen/ui-native';
import { StyleSheet, View } from 'react-native';
import { jobLabel, jobTone } from '../../lib/job';
import { api } from '../../services/api';

/** Screen 10: finished and cancelled deliveries with dates, status and earnings (PRD 6.6). */
export function HistoryScreen() {
  const history = usePastDeliveries(api);
  return (
    <PagedList
      query={history}
      empty={<EmptyState title="No deliveries yet" message="Deliveries you finish or decline will be listed here." />}
      render={(past) => (
        <Card>
          <View style={styles.row}>
            <Text variant="title">{past.orderNumber}</Text>
            <Badge label={jobLabel(past.status)} tone={jobTone(past.status)} />
          </View>
          <Text variant="small" color={colors.textMuted}>
            {past.deliveredAt ? `Delivered ${dateTime(past.deliveredAt)}` : `Assigned ${dateTime(past.assignedAt)}`}
          </Text>
          {past.rejectReason ? <Text variant="small" color={colors.textMuted}>Reason: {past.rejectReason}</Text> : null}
          {past.status === 'DELIVERED' && past.earning ? <Text variant="price">You earned {rupees(past.earning)}</Text> : null}
        </Card>
      )}
    />
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: space.sm },
});
