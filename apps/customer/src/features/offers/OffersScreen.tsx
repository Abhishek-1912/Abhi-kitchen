import { useOffers, type Offer } from '@abhikitchen/api-client';
import { Badge, Button, Card, colors, EmptyState, Text } from '@abhikitchen/ui-native';
import { useNavigation } from '@react-navigation/native';
import { useMutation } from '@tanstack/react-query';
import { useCheckout } from '../../app/checkout';
import { CartBar } from '../../components/CartBar';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { offerSummary } from '../../lib/offers';
import { date } from '../../lib/time';
import { api, errorMessage } from '../../services/api';
import { View } from 'react-native';

/** Screen 17. */
export function OffersScreen() {
  const offers = useOffers(api);
  return (
    <View style={{ flex: 1 }}>
      <Screen refreshing={offers.isRefetching} onRefresh={() => void offers.refetch()}>
        <QueryView query={offers}>
          {(list) =>
            list.length === 0 ? (
              <EmptyState title="No offers right now" message="New coupons appear here." />
            ) : (
              <>{list.map((offer) => <OfferCard key={offer.code} offer={offer} />)}</>
            )
          }
        </QueryView>
      </Screen>
      <CartBar />
    </View>
  );
}

function OfferCard({ offer }: { offer: Offer }) {
  const navigation = useNavigation();
  const { couponCode, applyCoupon } = useCheckout();
  const check = useMutation({
    mutationFn: () => api.coupons.validate(offer.code),
    onSuccess: () => {
      applyCoupon(offer.code);
      navigation.navigate('Cart');
    },
  });
  const applied = couponCode === offer.code;
  return (
    <Card>
      <Badge label={offer.code} tone="active" />
      <Text variant="title">{offerSummary(offer)}</Text>
      <Text variant="small" color={colors.textMuted}>Valid until {date(offer.expiryDate)}</Text>
      {check.error ? <Text variant="small" color={colors.error} accessibilityLiveRegion="polite">{errorMessage(check.error)}</Text> : null}
      <Button title={applied ? 'Applied' : 'Apply to cart'} kind="secondary" compact disabled={applied} busy={check.isPending} accessibilityLabel={applied ? `${offer.code} applied` : `Apply ${offer.code}`} onPress={() => check.mutate()} />
    </Card>
  );
}
