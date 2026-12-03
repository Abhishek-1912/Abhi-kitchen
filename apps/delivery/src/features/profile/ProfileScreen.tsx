import { useDeliveryProfile, useSettings } from '@abhikitchen/api-client';
import { Button, Card, colors, QueryView, Screen, Text, useConfirm } from '@abhikitchen/ui-native';
import { Linking } from 'react-native';
import { api, session } from '../../services/api';

const PRIVACY_URL = process.env.EXPO_PUBLIC_PRIVACY_URL;

/** Screen 11. The kitchen keeps the account details, so they are read-only here. */
export function ProfileScreen() {
  const profile = useDeliveryProfile(api);
  const settings = useSettings(api).data;
  const confirm = useConfirm();
  const signOut = async () => {
    const message = profile.data?.onDelivery ? 'You have a delivery under way. Location sharing stops while you are signed out.' : undefined;
    if (await confirm({ title: 'Sign out?', message, confirm: 'Sign out' })) await session.end();
  };
  return (
    <Screen refreshing={profile.isRefetching} onRefresh={() => void profile.refetch()}>
      <QueryView query={profile}>
        {(partner) => (
          <Card>
            <Text variant="headline">{partner.name}</Text>
            <Text color={colors.textMuted}>{partner.phone}</Text>
            {partner.email ? <Text color={colors.textMuted}>{partner.email}</Text> : null}
            <Text color={colors.textMuted}>{partner.vehicleType}{partner.vehicleNumber ? ` · ${partner.vehicleNumber}` : ''}</Text>
            <Text variant="small" color={colors.textMuted}>To change these details, contact the kitchen.</Text>
          </Card>
        )}
      </QueryView>
      <Card>
        <Text variant="section">Your location</Text>
        <Text variant="small" color={colors.textMuted}>It is collected only from the moment you accept a delivery until that delivery ends. A notification shows while it is being shared.</Text>
      </Card>
      <Card>
        <Text variant="section">Help</Text>
        {settings?.supportPhone ? <Button title={`Call ${settings.supportPhone}`} kind="secondary" compact onPress={() => void Linking.openURL(`tel:${settings.supportPhone}`)} /> : null}
        {PRIVACY_URL ? <Button title="Privacy policy" kind="text" onPress={() => void Linking.openURL(PRIVACY_URL)} /> : <Text variant="small" color={colors.textMuted}>The privacy policy has not been published yet.</Text>}
      </Card>
      <Button title="Sign out" kind="secondary" onPress={() => void signOut()} />
    </Screen>
  );
}
