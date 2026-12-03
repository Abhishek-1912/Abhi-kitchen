import type { ReactNode } from 'react';
import {
  ActivityIndicator,
  Pressable,
  StyleSheet,
  TextInput,
  View,
  type PressableProps,
  type StyleProp,
  type TextInputProps,
  type ViewStyle,
} from 'react-native';
import { Text } from './Text';
import { colors, fonts, radius, space } from './theme';

export interface ButtonProps extends Omit<PressableProps, 'style' | 'children'> {
  title: string;
  kind?: 'primary' | 'secondary' | 'text' | 'danger';
  busy?: boolean;
  compact?: boolean;
  style?: StyleProp<ViewStyle>;
}

export function Button({ title, kind = 'primary', busy, compact, disabled, style, ...rest }: ButtonProps) {
  const off = disabled || busy;
  const tint = kind === 'primary' ? colors.onPrimary : kind === 'danger' ? colors.error : colors.primary;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={title}
      accessibilityState={{ disabled: !!off, busy: !!busy }}
      disabled={off}
      {...rest}
      style={({ pressed }) => [
        styles.button,
        compact && styles.compact,
        kind === 'primary' && { backgroundColor: colors.primary },
        kind === 'secondary' && styles.outlined,
        kind === 'danger' && [styles.outlined, { borderColor: colors.error }],
        kind === 'text' && styles.bare,
        (pressed || off) && { opacity: off ? 0.45 : 0.8 },
        style,
      ]}
    >
      {busy ? <ActivityIndicator color={tint} /> : <Text variant="label" color={tint} center>{title}</Text>}
    </Pressable>
  );
}

export interface FieldProps extends TextInputProps {
  label: string;
  error?: string | null;
}

export function Field({ label, error, style, multiline, ...rest }: FieldProps) {
  return (
    <View style={{ gap: space.xs }}>
      <Text variant="label" color={colors.textMuted}>{label}</Text>
      <TextInput
        accessibilityLabel={label}
        placeholderTextColor={colors.outlineStrong}
        multiline={multiline}
        {...rest}
        style={[styles.input, multiline && styles.multiline, !!error && { borderColor: colors.error }, style]}
      />
      {error ? <Text variant="small" color={colors.error} accessibilityLiveRegion="polite">{error}</Text> : null}
    </View>
  );
}

export function Chip({ label, selected, onPress }: { label: string; selected?: boolean; onPress(): void }) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ selected: !!selected }}
      onPress={onPress}
      style={[styles.chip, selected && { backgroundColor: colors.inverse, borderColor: colors.inverse }]}
    >
      <Text variant="label" color={selected ? colors.onInverse : colors.text}>{label}</Text>
    </Pressable>
  );
}

export function Card({ children, style, onPress, label }: { children: ReactNode; style?: StyleProp<ViewStyle>; onPress?(): void; label?: string }) {
  if (!onPress) return <View style={[styles.card, style]}>{children}</View>;
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={label} onPress={onPress} style={({ pressed }) => [styles.card, style, pressed && { opacity: 0.85 }]}>
      {children}
    </Pressable>
  );
}

export function QuantityStepper({ value, onChange, min = 1, max = 50, name, busy }: { value: number; onChange(next: number): void; min?: number; max?: number; name: string; busy?: boolean }) {
  const step = (label: string, symbol: string, next: number, off: boolean) => (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={`${label} ${name}`}
      accessibilityState={{ disabled: off }}
      disabled={off}
      onPress={() => onChange(next)}
      style={[styles.stepButton, off && { opacity: 0.35 }]}
    >
      <Text variant="section" color={colors.primary}>{symbol}</Text>
    </Pressable>
  );
  return (
    <View style={styles.stepper}>
      {step('Fewer', '−', value - 1, !!busy || value <= min)}
      <Text variant="price" style={styles.count} accessibilityLabel={`Quantity ${value}`}>{value}</Text>
      {step('More', '+', value + 1, !!busy || value >= max)}
    </View>
  );
}

const styles = StyleSheet.create({
  button: { minHeight: 48, paddingHorizontal: space.lg, borderRadius: radius.full, alignItems: 'center', justifyContent: 'center' },
  compact: { minHeight: 44, paddingHorizontal: space.md },
  outlined: { borderWidth: 1, borderColor: colors.primary, backgroundColor: colors.surface },
  bare: { paddingHorizontal: space.sm },
  input: { minHeight: 48, borderWidth: 1, borderColor: colors.outline, borderRadius: radius.md, backgroundColor: colors.surface, paddingHorizontal: 14, fontFamily: fonts.body, fontSize: 16, color: colors.text },
  multiline: { minHeight: 96, paddingTop: 12, textAlignVertical: 'top' },
  chip: { minHeight: 44, paddingHorizontal: space.md, borderRadius: radius.full, borderWidth: 1, borderColor: colors.outline, backgroundColor: colors.surface, justifyContent: 'center' },
  card: { backgroundColor: colors.surface, borderRadius: radius.md, borderWidth: 1, borderColor: colors.outline, padding: space.md, gap: space.sm },
  stepper: { flexDirection: 'row', alignItems: 'center', borderWidth: 1, borderColor: colors.outline, borderRadius: radius.full, backgroundColor: colors.surface },
  stepButton: { width: 44, height: 44, alignItems: 'center', justifyContent: 'center' },
  count: { minWidth: 24, textAlign: 'center' },
});
