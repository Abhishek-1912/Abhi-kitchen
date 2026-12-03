import { useCart } from '@abhikitchen/api-client';
import { colors, radius, space, Text } from '@abhikitchen/ui-native';
import { useNavigation } from '@react-navigation/native';
import { Pressable, StyleSheet } from 'react-native';
import { rupees } from '../lib/money';
import { api } from '../services/api';

/** Shortcut to the cart whenever it holds something. */
export function CartBar() {
  const navigation = useNavigation();
  const cart = useCart(api).data;
  if (!cart || cart.items.length === 0) return null;
  const count = `${cart.itemCount} ${cart.itemCount === 1 ? 'item' : 'items'}`;
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={`View cart, ${count}, ${rupees(cart.subtotal)}`} onPress={() => navigation.navigate('Cart')} style={styles.bar}>
      <Text variant="label" color={colors.onPrimary}>{count} · {rupees(cart.subtotal)} plus charges</Text>
      <Text variant="label" color={colors.onPrimary}>View cart →</Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  bar: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', minHeight: 52, margin: space.md, marginTop: space.sm, paddingHorizontal: space.md, borderRadius: radius.lg, backgroundColor: colors.primary },
});
