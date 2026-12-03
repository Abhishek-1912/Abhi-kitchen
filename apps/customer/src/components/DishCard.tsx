import { keys, useCartChange, type FoodItem } from '@abhikitchen/api-client';
import { Button, Card, colors, space, Text, VegMark } from '@abhikitchen/ui-native';
import { useNavigation } from '@react-navigation/native';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Pressable, StyleSheet, View } from 'react-native';
import { rupees } from '../lib/money';
import { api, errorMessage } from '../services/api';
import { useToast } from './Toast';
import { Picture } from './Picture';

export function DishCard({ dish }: { dish: FoodItem }) {
  const navigation = useNavigation();
  const queries = useQueryClient();
  const toast = useToast();
  const add = useCartChange(api, (client, foodItemId: string) => client.cart.add({ foodItemId, quantity: 1, addonIds: [] }));
  const open = () => navigation.navigate('FoodDetail', { id: dish.id });
  // A dish with add-ons has to be opened so they can be chosen; a plain one goes straight into the cart.
  const quickAdd = useMutation({
    mutationFn: () => queries.fetchQuery({ queryKey: keys.item(dish.id), queryFn: () => api.menu.item(dish.id) }),
    onSuccess: (detail) => {
      if (detail.addonGroups.length > 0) return open();
      add.mutate(dish.id, {
        onSuccess: () => toast(`${dish.name} added to your cart`),
        onError: (error) => toast(errorMessage(error)),
      });
    },
    onError: (error) => toast(errorMessage(error)),
  });

  return (
    <Card>
      <View style={styles.row}>
        {/* Opening the dish and adding it are two separate controls, so a screen reader can reach both. */}
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={`${dish.name}, ${rupees(dish.price)}, ${dish.veg ? 'vegetarian' : 'non-vegetarian'}${dish.available ? '' : ', unavailable'}`}
          onPress={open}
          style={styles.text}
        >
          <VegMark veg={dish.veg} />
          <Text variant="title">{dish.name}</Text>
          {dish.description ? <Text variant="small" color={colors.textMuted} numberOfLines={2}>{dish.description}</Text> : null}
          <Text variant="price">{rupees(dish.price)}</Text>
          <Text variant="small" color={colors.textMuted}>{dish.preparationTimeMin} mins to prepare</Text>
        </Pressable>
        <View style={styles.side}>
          <Pressable onPress={open} accessible={false} tabIndex={-1}>
            <Picture uri={dish.imageUrl} name={dish.name} style={styles.picture} />
          </Pressable>
          {dish.available ? (
            <Button title="Add" kind="secondary" compact busy={quickAdd.isPending || add.isPending} accessibilityLabel={`Add ${dish.name}`} onPress={() => quickAdd.mutate()} />
          ) : (
            <Text variant="label" color={colors.error} center>Unavailable</Text>
          )}
        </View>
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', gap: space.md },
  text: { flex: 1, gap: space.xs },
  side: { width: 96, gap: space.sm },
  picture: { width: 96, height: 96 },
});
