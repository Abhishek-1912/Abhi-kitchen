import { StyleSheet, View } from 'react-native';
import { Text } from './Text';
import { colors, radius, space } from './theme';

const TONES = {
  active: [colors.accentSoft, colors.onAccentSoft],
  success: [colors.successSoft, colors.success],
  stopped: [colors.errorSoft, colors.error],
  info: [colors.infoSoft, colors.info],
} as const;

export type BadgeTone = keyof typeof TONES;

export function Badge({ label, tone = 'info' }: { label: string; tone?: BadgeTone }) {
  const [background, ink] = TONES[tone];
  return (
    <View style={[styles.badge, { backgroundColor: background }]}>
      <Text variant="small" color={ink}>{label}</Text>
    </View>
  );
}

/** The square-and-dot mark used on Indian menus; the label carries the meaning for screen readers. */
export function VegMark({ veg }: { veg: boolean }) {
  const color = veg ? colors.veg : colors.nonVeg;
  return (
    <View accessible accessibilityLabel={veg ? 'Vegetarian' : 'Non-vegetarian'} style={[styles.mark, { borderColor: color }]}>
      <View style={[styles.dot, { backgroundColor: color, borderRadius: veg ? 4 : 1 }]} />
    </View>
  );
}

export function PriceRow({ label, value, strong, positive }: { label: string; value: string; strong?: boolean; positive?: boolean }) {
  const ink = positive ? colors.success : colors.text;
  return (
    <View style={styles.row} accessible accessibilityLabel={`${label} ${value}`}>
      <Text variant={strong ? 'section' : 'body'} color={positive ? ink : strong ? colors.text : colors.textMuted} style={{ flex: 1 }}>{label}</Text>
      <Text variant="price" color={ink} style={strong && { fontSize: 18, lineHeight: 24 }}>{value}</Text>
    </View>
  );
}

export function Notice({ text, tone = 'info' }: { text: string; tone?: BadgeTone }) {
  const [background, ink] = TONES[tone];
  return (
    <View style={[styles.notice, { backgroundColor: background }]} accessibilityLiveRegion="polite">
      <Text variant="label" color={ink}>{text}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  badge: { alignSelf: 'flex-start', paddingHorizontal: 10, paddingVertical: 3, borderRadius: radius.full },
  mark: { width: 16, height: 16, borderWidth: 1.5, borderRadius: 3, alignItems: 'center', justifyContent: 'center' },
  dot: { width: 8, height: 8 },
  row: { flexDirection: 'row', alignItems: 'center', gap: space.md },
  notice: { padding: 12, borderRadius: radius.md },
});
