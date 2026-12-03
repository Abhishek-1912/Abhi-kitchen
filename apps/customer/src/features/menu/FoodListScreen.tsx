import { useCategories, useDishPages } from '@abhikitchen/api-client';
import { Chip, colors, EmptyState, Field, space } from '@abhikitchen/ui-native';
import { useEffect, useState } from 'react';
import { ScrollView, StyleSheet, View } from 'react-native';
import type { AppProps } from '../../app/types';
import { CartBar } from '../../components/CartBar';
import { DishCard } from '../../components/DishCard';
import { PagedList } from '../../components/PagedList';
import { api } from '../../services/api';

function useSettled(value: string, delayMs: number) {
  const [settled, setSettled] = useState(value);
  useEffect(() => {
    const timer = setTimeout(() => setSettled(value), delayMs);
    return () => clearTimeout(timer);
  }, [value, delayMs]);
  return settled;
}

/** Screen 6: the menu by category, with search and a vegetarian filter. */
export function FoodListScreen({ route, navigation }: AppProps<'FoodList'>) {
  const [category, setCategory] = useState(route.params?.categoryId);
  const [text, setText] = useState('');
  const [vegOnly, setVegOnly] = useState(false);
  const q = useSettled(text.trim(), 350);
  const categories = useCategories(api).data ?? [];
  const dishes = useDishPages(api, { category: q ? undefined : category, veg: vegOnly || undefined, q: q || undefined });
  const name = categories.find((c) => c.id === category)?.name;

  useEffect(() => {
    navigation.setOptions({ title: q ? 'Search' : (name ?? 'Menu') });
  }, [navigation, name, q]);

  return (
    <View style={styles.screen}>
      <View style={styles.filters}>
        <Field label="Search dishes" value={text} onChangeText={setText} autoFocus={route.params?.search} placeholder="Biryani, paneer…" autoCorrect={false} returnKeyType="search" maxLength={100} />
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm }} keyboardShouldPersistTaps="handled">
          <Chip label="Veg only" selected={vegOnly} onPress={() => setVegOnly((v) => !v)} />
          {q ? null : (
            <>
              <Chip label="All" selected={!category} onPress={() => setCategory(undefined)} />
              {categories.map((c) => <Chip key={c.id} label={c.name} selected={c.id === category} onPress={() => setCategory(c.id)} />)}
            </>
          )}
        </ScrollView>
      </View>
      <View style={{ flex: 1 }}>
        <PagedList
          query={dishes}
          render={(dish) => <DishCard dish={dish} />}
          empty={<EmptyState title="No dishes found" message={q ? `Nothing matches “${q}”.` : 'Nothing here yet.'} />}
        />
      </View>
      <CartBar />
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background },
  filters: { padding: space.md, paddingBottom: 0, gap: space.sm },
});
