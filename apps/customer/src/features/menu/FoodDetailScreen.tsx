import { useCart, useCartChange, useDish, type CartLine, type FoodItemDetail } from '@abhikitchen/api-client';
import { Badge, Button, Card, colors, Notice, QuantityStepper, radius, space, Text, VegMark } from '@abhikitchen/ui-native';
import Ionicons from '@expo/vector-icons/Ionicons';
import { useState } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import type { AppProps } from '../../app/types';
import { Picture } from '../../components/Picture';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { useToast } from '../../components/Toast';
import { addonProblem, groupRule, toggleAddon } from '../../lib/addons';
import { rupees } from '../../lib/money';
import { api, errorMessage } from '../../services/api';

/** Screen 7: a dish with its add-ons. Also used to change the add-ons of a line already in the cart. */
export function FoodDetailScreen({ route, navigation }: AppProps<'FoodDetail'>) {
  const dish = useDish(api, route.params.id);
  const cart = useCart(api);
  const line = cart.data?.items.find((l) => l.id === route.params.lineId);
  // An existing line has to arrive before the choices can start from it.
  if (route.params.lineId && !cart.data) return <QueryView query={cart}>{() => null}</QueryView>;
  return <QueryView query={dish}>{(detail) => <Dish detail={detail} line={line} done={() => navigation.goBack()} />}</QueryView>;
}

function Dish({ detail, line, done }: { detail: FoodItemDetail; line?: CartLine; done(): void }) {
  const { item, addonGroups } = detail;
  const toast = useToast();
  const offered = new Set(addonGroups.flatMap((g) => g.addons.filter((a) => a.active).map((a) => a.id)));
  const [selected, setSelected] = useState<string[]>(() => line?.addons.map((a) => a.id).filter((id) => offered.has(id)) ?? []);
  const [quantity, setQuantity] = useState(line?.quantity ?? 1);
  const missing = addonProblem(addonGroups, selected);
  const save = useCartChange(api, (client) =>
    line ? client.cart.change(line.id, { quantity, addonIds: selected }) : client.cart.add({ foodItemId: item.id, quantity, addonIds: selected }),
  );
  const submit = () =>
    save.mutate(undefined, {
      onSuccess: () => {
        toast(line ? 'Cart updated' : `${item.name} added to your cart`);
        done();
      },
    });

  return (
    <Screen
      footer={
        <>
          {save.error ? <Notice text={errorMessage(save.error)} tone="stopped" /> : null}
          {item.available && missing ? <Text variant="small" color={colors.textMuted}>{missing}</Text> : null}
          <View style={styles.footer}>
            <QuantityStepper value={quantity} onChange={setQuantity} name={item.name} />
            <Button title={!item.available ? 'Unavailable' : line ? 'Update cart' : 'Add to cart'} disabled={!item.available || !!missing} busy={save.isPending} onPress={submit} style={{ flex: 1 }} />
          </View>
        </>
      }
    >
      <Picture uri={item.imageUrl} name={item.name} style={styles.picture} />
      <View style={styles.line}>
        <VegMark veg={item.veg} />
        <Text variant="small" color={colors.textMuted}>{item.veg ? 'Vegetarian' : 'Non-vegetarian'} · {item.preparationTimeMin} mins to prepare</Text>
      </View>
      <Text variant="headline">{item.name}</Text>
      {item.description ? <Text color={colors.textMuted}>{item.description}</Text> : null}
      <Text variant="price" style={{ fontSize: 20, lineHeight: 28 }}>{rupees(item.price)}</Text>
      {item.available ? <Badge label="Available now" tone="success" /> : <Badge label="Not available right now" tone="stopped" />}

      {addonGroups.map((group) => (
        <Card key={group.id}>
          <Text variant="section">{group.name}</Text>
          <Text variant="small" color={colors.textMuted}>{groupRule(group)}</Text>
          {group.addons.filter((a) => a.active).map((addon) => {
            const on = selected.includes(addon.id);
            const single = group.maxSelect === 1;
            return (
              <Pressable
                key={addon.id}
                accessibilityRole={single ? 'radio' : 'checkbox'}
                accessibilityState={{ checked: on }}
                accessibilityLabel={`${addon.name}, plus ${rupees(addon.price)}`}
                onPress={() => setSelected((s) => toggleAddon(group, s, addon.id))}
                style={styles.option}
              >
                <Ionicons name={single ? (on ? 'radio-button-on' : 'radio-button-off') : on ? 'checkbox' : 'square-outline'} size={22} color={on ? colors.primary : colors.outlineStrong} />
                <Text style={{ flex: 1 }}>{addon.name}</Text>
                <Text variant="price">+{rupees(addon.price)}</Text>
              </Pressable>
            );
          })}
        </Card>
      ))}
    </Screen>
  );
}

const styles = StyleSheet.create({
  picture: { width: '100%', height: 220, borderRadius: radius.lg },
  line: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  option: { flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 44 },
  footer: { flexDirection: 'row', alignItems: 'center', gap: space.md },
});
