import { Button, colors, space, Text } from '@abhikitchen/ui-native';
import { ActivityIndicator, StyleSheet, View } from 'react-native';

/** Screen 1: shown while the stored sign-in is checked, and when the server cannot be reached to check it. */
export function SplashScreen({ unreachable, onRetry, onSignOut }: { unreachable: boolean; onRetry(): void; onSignOut(): void }) {
  return (
    <View style={styles.screen}>
      <Text variant="display" color={colors.onPrimary} center>Abhi Kitchen</Text>
      <Text color={colors.onPrimary} center>Cooked fresh, delivered from our own kitchen</Text>
      {unreachable ? (
        <View style={styles.panel}>
          <Text center>Cannot reach the server. Check your connection and try again.</Text>
          <Button title="Try again" onPress={onRetry} />
          <Button title="Sign out" kind="text" onPress={onSignOut} />
        </View>
      ) : (
        <ActivityIndicator color={colors.onPrimary} accessibilityLabel="Loading" />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.primary, alignItems: 'center', justifyContent: 'center', gap: space.md, padding: space.lg },
  panel: { alignSelf: 'stretch', backgroundColor: colors.surface, borderRadius: 16, padding: space.lg, gap: space.sm },
});
