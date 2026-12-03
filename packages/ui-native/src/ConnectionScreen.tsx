import { StyleSheet, Text, View } from 'react-native';
import { colors } from './theme';

export type Connection = 'checking' | 'connected' | 'offline';

const LABELS: Record<Connection, string> = {
  checking: 'Checking the server…',
  connected: 'Connected to the server',
  offline: 'Cannot reach the server',
};

/** Setup placeholder shown until the real screens are built. */
export function ConnectionScreen({ title, connection }: { title: string; connection: Connection }) {
  const color = connection === 'connected' ? colors.success : connection === 'offline' ? colors.error : colors.textMuted;
  return (
    <View style={styles.container}>
      <Text style={styles.title} accessibilityRole="header">{title}</Text>
      <Text style={{ color, fontSize: 16 }} accessibilityLiveRegion="polite">{LABELS[connection]}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, alignItems: 'center', justifyContent: 'center', gap: 12, padding: 16, backgroundColor: colors.background },
  title: { fontSize: 24, fontWeight: '700', color: colors.text },
});
