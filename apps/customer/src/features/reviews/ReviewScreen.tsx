import { keys } from '@abhikitchen/api-client';
import { Button, colors, Field, Notice, space, Text } from '@abhikitchen/ui-native';
import Ionicons from '@expo/vector-icons/Ionicons';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import type { AppProps } from '../../app/types';
import { Screen } from '../../components/Screen';
import { useToast } from '../../components/Toast';
import { api, errorMessage } from '../../services/api';

/** Screen 18: only a delivered order reaches here, and the server checks it again. */
export function ReviewScreen({ route, navigation }: AppProps<'Review'>) {
  const { orderId, orderNumber } = route.params;
  const queries = useQueryClient();
  const toast = useToast();
  const [rating, setRating] = useState(0);
  const [comment, setComment] = useState('');
  const send = useMutation({
    mutationFn: () => api.orders.review(orderId, { rating, comment: comment.trim() || undefined }),
    onSuccess: async () => {
      await queries.resetQueries({ queryKey: keys.reviews });
      toast('Thank you for your review');
      navigation.goBack();
    },
  });
  return (
    <Screen footer={<Button title="Submit review" disabled={!rating} busy={send.isPending} onPress={() => send.mutate()} />}>
      <Text variant="headline">How was order {orderNumber}?</Text>
      <View style={styles.stars} accessibilityRole="radiogroup">
        {[1, 2, 3, 4, 5].map((star) => (
          <Pressable key={star} accessibilityRole="radio" accessibilityState={{ checked: rating === star }} accessibilityLabel={`${star} ${star === 1 ? 'star' : 'stars'}`} onPress={() => setRating(star)} style={styles.star}>
            <Ionicons name={star <= rating ? 'star' : 'star-outline'} size={36} color={star <= rating ? colors.accent : colors.outlineStrong} />
          </Pressable>
        ))}
      </View>
      <Field label="Tell us more (optional)" value={comment} onChangeText={setComment} multiline maxLength={1000} />
      {send.error ? <Notice tone="stopped" text={errorMessage(send.error)} /> : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  stars: { flexDirection: 'row', justifyContent: 'center', gap: space.xs },
  star: { width: 52, height: 52, alignItems: 'center', justifyContent: 'center' },
});
