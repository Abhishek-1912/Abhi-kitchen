import { useReviewPages } from '@abhikitchen/api-client';
import { Card, colors, EmptyState, Text } from '@abhikitchen/ui-native';
import { View } from 'react-native';
import type { AppProps } from '../../app/types';
import { PagedList } from '../../components/PagedList';
import { date } from '../../lib/time';
import { api } from '../../services/api';

export function MyReviewsScreen({ navigation }: AppProps<'MyReviews'>) {
  const reviews = useReviewPages(api);
  return (
    <View style={{ flex: 1, backgroundColor: colors.background }}>
      <PagedList
        query={reviews}
        empty={<EmptyState title="No reviews yet" message="Rate an order after it is delivered." />}
        render={(review) => (
          <Card onPress={() => navigation.navigate('OrderDetail', { orderId: review.orderId })} label={`Review of ${review.orderNumber}, ${review.rating} out of 5`}>
            <Text variant="price">{review.orderNumber}</Text>
            <Text color={colors.accent}>{'★'.repeat(review.rating)}{'☆'.repeat(5 - review.rating)}</Text>
            {review.comment ? <Text>{review.comment}</Text> : null}
            <Text variant="small" color={colors.textMuted}>{date(review.createdAt)}</Text>
          </Card>
        )}
      />
    </View>
  );
}
