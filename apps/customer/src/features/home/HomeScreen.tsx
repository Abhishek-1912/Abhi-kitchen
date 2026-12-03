import { useBanners, useCategories, useDishes, useLatestNotifications, useOffers, useSettings } from '@abhikitchen/api-client';
import { Badge, Card, Chip, colors, ErrorState, Loading, Notice, radius, space, Text } from '@abhikitchen/ui-native';
import Ionicons from '@expo/vector-icons/Ionicons';
import { useNavigation } from '@react-navigation/native';
import { useQueryClient } from '@tanstack/react-query';
import { useState, type ComponentProps } from 'react';
import { Pressable, RefreshControl, ScrollView, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useDeliveryAddress } from '../../app/checkout';
import { CartBar } from '../../components/CartBar';
import { DishCard } from '../../components/DishCard';
import { Picture } from '../../components/Picture';
import { kitchenNotice, offerSummary } from '../../lib/offers';
import { api, errorMessage } from '../../services/api';

function IconButton({ icon, label, onPress, dot }: { icon: ComponentProps<typeof Ionicons>['name']; label: string; onPress(): void; dot?: boolean }) {
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={label} onPress={onPress} style={styles.icon}>
      <Ionicons name={icon} size={22} color={colors.text} />
      {dot ? <View style={styles.dot} /> : null}
    </Pressable>
  );
}

/** Screen 4: everything PRD 5.2 asks the home screen to hold. */
export function HomeScreen() {
  const navigation = useNavigation();
  const insets = useSafeAreaInsets();
  const queries = useQueryClient();
  const { address } = useDeliveryAddress();
  const settings = useSettings(api);
  const banners = useBanners(api);
  const categories = useCategories(api);
  const featured = useDishes(api, { featured: true, size: 10 });
  const popular = useDishes(api, { popular: true, size: 10 });
  const offers = useOffers(api);
  const unread = useLatestNotifications(api).data?.items.some((n) => !n.read);
  const [refreshing, setRefreshing] = useState(false);
  const notice = settings.data ? kitchenNotice(settings.data) : null;

  const refresh = async () => {
    setRefreshing(true);
    await queries.refetchQueries({ type: 'active' });
    setRefreshing(false);
  };

  return (
    <View style={[styles.screen, { paddingTop: insets.top }]}>
      <View style={styles.header}>
        <View style={{ flex: 1 }}>
          <Text variant="headline" color={colors.primary}>Abhi Kitchen</Text>
          <Pressable accessibilityRole="button" accessibilityLabel={`Deliver to ${address?.label ?? address?.street ?? 'add an address'}. Change`} onPress={() => navigation.navigate('Addresses', { select: true })} style={styles.location}>
            <Ionicons name="location-outline" size={16} color={colors.textMuted} />
            <Text variant="label" numberOfLines={1} style={{ flexShrink: 1 }}>
              {address ? `${address.label ? `${address.label} · ` : ''}${address.street}` : 'Add a delivery address'}
            </Text>
            <Ionicons name="chevron-down" size={16} color={colors.textMuted} />
          </Pressable>
        </View>
        <IconButton icon="receipt-outline" label="Order history" onPress={() => navigation.navigate('Tabs', { screen: 'Orders' })} />
        <IconButton icon="notifications-outline" label={unread ? 'Notifications, unread' : 'Notifications'} dot={unread} onPress={() => navigation.navigate('Notifications')} />
        <IconButton icon="cart-outline" label="Cart" onPress={() => navigation.navigate('Cart')} />
      </View>

      <ScrollView contentContainerStyle={styles.content} refreshControl={<RefreshControl refreshing={refreshing} onRefresh={() => void refresh()} tintColor={colors.primary} />}>
        <Pressable accessibilityRole="search" accessibilityLabel="Search dishes" onPress={() => navigation.navigate('FoodList', { search: true })} style={styles.search}>
          <Ionicons name="search" size={20} color={colors.outlineStrong} />
          <Text color={colors.outlineStrong}>Search for dishes</Text>
        </Pressable>

        {notice ? <Notice text={notice} tone="active" /> : null}
        {address && !address.deliverable ? <Notice text="We do not deliver to this address. Choose another to order." tone="stopped" /> : null}

        {banners.data?.length ? (
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.md }}>
            {banners.data.map((banner) => (
              <View key={banner.id} style={styles.banner}>
                <Picture uri={banner.imageUrl} name={banner.title} style={styles.bannerImage} />
                <Text variant="label">{banner.title}</Text>
              </View>
            ))}
          </ScrollView>
        ) : null}

        {offers.data?.length ? (
          <View style={styles.section}>
            <SectionTitle title="Offers and coupons" action="See all" onAction={() => navigation.navigate('Tabs', { screen: 'Offers' })} />
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm }}>
              {offers.data.map((offer) => (
                <Card key={offer.code} style={styles.offer} onPress={() => navigation.navigate('Tabs', { screen: 'Offers' })} label={`Coupon ${offer.code}, ${offerSummary(offer)}`}>
                  <Badge label={offer.code} tone="active" />
                  <Text variant="small">{offerSummary(offer)}</Text>
                </Card>
              ))}
            </ScrollView>
          </View>
        ) : null}

        {categories.data?.length ? (
          <View style={styles.section}>
            <SectionTitle title="Categories" action="See all" onAction={() => navigation.navigate('Categories')} />
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm }}>
              {categories.data.map((category) => (
                <Chip key={category.id} label={category.name} onPress={() => navigation.navigate('FoodList', { categoryId: category.id })} />
              ))}
            </ScrollView>
          </View>
        ) : null}

        {featured.data?.items.length ? (
          <View style={styles.section}>
            <SectionTitle title="Featured" />
            {featured.data.items.map((dish) => <DishCard key={dish.id} dish={dish} />)}
          </View>
        ) : null}

        {popular.data?.items.length ? (
          <View style={styles.section}>
            <SectionTitle title="Popular dishes" />
            {popular.data.items.map((dish) => <DishCard key={dish.id} dish={dish} />)}
          </View>
        ) : null}

        {categories.isPending ? <Loading label="Loading the menu…" /> : null}
        {categories.error && !categories.data ? <ErrorState message={errorMessage(categories.error)} onRetry={() => void refresh()} /> : null}
        <Card onPress={() => navigation.navigate('FoodList')} label="See the full menu">
          <Text variant="title" color={colors.primary} center>See the full menu →</Text>
        </Card>
      </ScrollView>
      <CartBar />
    </View>
  );
}

function SectionTitle({ title, action, onAction }: { title: string; action?: string; onAction?(): void }) {
  return (
    <View style={styles.sectionTitle}>
      <Text variant="section">{title}</Text>
      {action ? (
        <Pressable accessibilityRole="button" accessibilityLabel={`${action}: ${title}`} onPress={onAction} style={styles.more}>
          <Text variant="label" color={colors.primary}>{action}</Text>
        </Pressable>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background },
  header: { flexDirection: 'row', alignItems: 'center', paddingHorizontal: space.md, paddingBottom: space.sm, gap: space.xs },
  location: { flexDirection: 'row', alignItems: 'center', gap: space.xs, minHeight: 32 },
  icon: { width: 44, height: 44, alignItems: 'center', justifyContent: 'center' },
  dot: { position: 'absolute', top: 9, right: 10, width: 9, height: 9, borderRadius: 5, backgroundColor: colors.primary },
  content: { padding: space.md, gap: space.lg },
  search: { flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 48, paddingHorizontal: space.md, borderRadius: radius.full, borderWidth: 1, borderColor: colors.outline, backgroundColor: colors.surface },
  banner: { width: 280, gap: space.xs },
  bannerImage: { width: 280, height: 140, borderRadius: radius.lg },
  offer: { width: 200 },
  section: { gap: space.sm },
  sectionTitle: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  more: { minHeight: 44, justifyContent: 'center', paddingHorizontal: space.sm },
});
