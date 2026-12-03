import { useCategories } from '@abhikitchen/api-client';
import { Card, EmptyState, space, Text } from '@abhikitchen/ui-native';
import { StyleSheet, View } from 'react-native';
import type { AppProps } from '../../app/types';
import { CartBar } from '../../components/CartBar';
import { Picture } from '../../components/Picture';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { api } from '../../services/api';

/** Screen 5. */
export function CategoriesScreen({ navigation }: AppProps<'Categories'>) {
  const categories = useCategories(api);
  return (
    <View style={{ flex: 1 }}>
      <Screen refreshing={categories.isRefetching} onRefresh={() => void categories.refetch()}>
        <QueryView query={categories}>
          {(list) =>
            list.length === 0 ? (
              <EmptyState title="The menu is not ready yet" message="Please check back soon." />
            ) : (
              <View style={styles.grid}>
                {list.map((category) => (
                  <Card key={category.id} style={styles.tile} label={category.name} onPress={() => navigation.navigate('FoodList', { categoryId: category.id })}>
                    <Picture uri={category.imageUrl} name={category.name} style={styles.picture} />
                    <Text variant="title" center>{category.name}</Text>
                  </Card>
                ))}
              </View>
            )
          }
        </QueryView>
      </Screen>
      <CartBar />
    </View>
  );
}

const styles = StyleSheet.create({
  grid: { flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', rowGap: space.md },
  tile: { width: '48%' },
  picture: { width: '100%', height: 100 },
});
