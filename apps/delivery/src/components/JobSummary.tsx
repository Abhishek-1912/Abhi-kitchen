import { rupees, type Job } from '@abhikitchen/api-client';
import { Badge, Card, colors, PriceRow, space, Text } from '@abhikitchen/ui-native';
import { StyleSheet, View } from 'react-native';
import { jobLabel, jobTone } from '../lib/job';

export function JobHeading({ job }: { job: Job }) {
  return (
    <View style={styles.heading}>
      <Text variant="headline">{job.orderNumber}</Text>
      <Badge label={jobLabel(job.status)} tone={jobTone(job.status)} />
    </View>
  );
}

/** What is owed at the door, and what the partner earns. */
export function Money({ job }: { job: Job }) {
  return (
    <Card>
      <PriceRow label={job.cashToCollect ? 'Cash to collect' : 'Nothing to collect'} value={rupees(job.cashToCollect ?? '0')} strong />
      {job.earning ? <PriceRow label="Your earning" value={rupees(job.earning)} /> : null}
    </Card>
  );
}

export function Items({ job }: { job: Job }) {
  if (!job.items) return null;
  return (
    <Card>
      <Text variant="section">Food</Text>
      {job.items.map((item, index) => (
        <View key={`${item.foodItemId}-${index}`}>
          <Text variant="title">{item.quantity} × {item.name}</Text>
          {item.addons.map((addon) => <Text key={addon.name} variant="small" color={colors.textMuted}>+ {addon.name}</Text>)}
        </View>
      ))}
    </Card>
  );
}

const styles = StyleSheet.create({
  heading: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: space.sm, flexWrap: 'wrap' },
});
