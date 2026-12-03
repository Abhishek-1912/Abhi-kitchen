import { keys, useConsent, useProfile, useSettings } from '@abhikitchen/api-client';
import { Button, Card, colors, space, Text, useConfirm } from '@abhikitchen/ui-native';
import Ionicons from '@expo/vector-icons/Ionicons';
import { useNavigation } from '@react-navigation/native';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Linking, Pressable, StyleSheet, Switch, View } from 'react-native';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { useToast } from '../../components/Toast';
import { api, errorMessage, session } from '../../services/api';

const PRIVACY_URL = process.env.EXPO_PUBLIC_PRIVACY_URL;

function Row({ title, onPress }: { title: string; onPress(): void }) {
  return (
    <Pressable accessibilityRole="button" onPress={onPress} style={styles.row}>
      <Text style={{ flex: 1 }}>{title}</Text>
      <Ionicons name="chevron-forward" size={18} color={colors.outlineStrong} />
    </Pressable>
  );
}

/** Screen 16. */
export function ProfileScreen() {
  const navigation = useNavigation();
  const profile = useProfile(api);
  const settings = useSettings(api).data;
  const confirm = useConfirm();
  const toast = useToast();

  const signOut = async () => {
    if (await confirm({ title: 'Sign out?', confirm: 'Sign out' })) await session.end();
  };
  const remove = useMutation({
    mutationFn: () => api.profile.remove(),
    onSuccess: () => {
      toast('Your account has been deleted');
      return session.end();
    },
  });
  const deleteAccount = async () => {
    const yes = await confirm({
      title: 'Delete your account?',
      message: 'Your name, contacts, addresses and cart are removed and you are signed out. Order records are kept as the law requires. This cannot be undone.',
      confirm: 'Delete my account',
      cancel: 'Keep my account',
      destructive: true,
    });
    if (yes) remove.mutate();
  };

  return (
    <Screen refreshing={profile.isRefetching} onRefresh={() => void profile.refetch()}>
      <QueryView query={profile}>
        {(user) => (
          <Card>
            <Text variant="headline">{user.name}</Text>
            <Text color={colors.textMuted}>{user.phone}{user.phoneVerified ? ' · verified' : ''}</Text>
            {user.email ? <Text color={colors.textMuted}>{user.email}{user.emailVerified ? ' · verified' : ''}</Text> : null}
            <Button title="Edit profile" kind="secondary" compact onPress={() => navigation.navigate('EditProfile')} />
          </Card>
        )}
      </QueryView>

      <Card>
        <Row title="Saved addresses" onPress={() => navigation.navigate('Addresses')} />
        <Row title="Order history" onPress={() => navigation.navigate('Tabs', { screen: 'Orders' })} />
        <Row title="My reviews" onPress={() => navigation.navigate('MyReviews')} />
        <Row title="Notifications" onPress={() => navigation.navigate('Notifications')} />
      </Card>

      <Consent />

      <Card>
        <Text variant="section">Help</Text>
        {settings?.supportPhone ? <Row title={`Call ${settings.supportPhone}`} onPress={() => void Linking.openURL(`tel:${settings.supportPhone}`)} /> : null}
        {settings?.supportEmail ? <Row title={`Email ${settings.supportEmail}`} onPress={() => void Linking.openURL(`mailto:${settings.supportEmail}`)} /> : null}
        {PRIVACY_URL ? <Row title="Privacy policy" onPress={() => void Linking.openURL(PRIVACY_URL)} /> : <Text variant="small" color={colors.textMuted}>The privacy policy has not been published yet.</Text>}
      </Card>

      <Button title="Sign out" kind="secondary" onPress={() => void signOut()} />
      {remove.error ? <Text color={colors.error}>{errorMessage(remove.error)}</Text> : null}
      <Button title="Delete account" kind="text" busy={remove.isPending} onPress={() => void deleteAccount()} />
    </Screen>
  );
}

/** Promotional messages are off until the customer turns them on; order updates always arrive (PRD 5.9). */
function Consent() {
  const queries = useQueryClient();
  const consent = useConsent(api);
  const save = useMutation({
    mutationFn: (promotional: boolean) => api.notifications.setConsent(promotional),
    onSuccess: (saved) => queries.setQueryData(keys.consent, saved),
  });
  const on = save.isPending ? save.variables : (consent.data?.promotional ?? false);
  return (
    <Card>
      <View style={styles.row}>
        <View style={{ flex: 1 }}>
          <Text variant="title">Offers and promotions</Text>
          <Text variant="small" color={colors.textMuted}>Allow promotional messages. Order updates are sent either way.</Text>
        </View>
        <Switch accessibilityLabel="Allow promotional messages" value={on} disabled={!consent.data || save.isPending} onValueChange={(v) => save.mutate(v)} trackColor={{ true: colors.primary }} />
      </View>
      {save.error || consent.error ? <Text variant="small" color={colors.error}>{errorMessage(save.error ?? consent.error)}</Text> : null}
    </Card>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 48 },
});
