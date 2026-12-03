import { useHeaderHeight } from '@react-navigation/elements';
import type { ReactNode } from 'react';
import { KeyboardAvoidingView, RefreshControl, ScrollView, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { colors, space } from './theme';

interface Props {
  children: ReactNode;
  /** Fixed to the bottom, for the main action of the screen. */
  footer?: ReactNode;
  refreshing?: boolean;
  onRefresh?(): void;
  scroll?: boolean;
}

export function Screen({ children, footer, refreshing = false, onRefresh, scroll = true }: Props) {
  const insets = useSafeAreaInsets();
  const headerHeight = useHeaderHeight();
  return (
    <KeyboardAvoidingView
      style={styles.fill}
      // Android draws edge to edge, so the window does not shrink for the keyboard by itself.
      behavior="padding"
      keyboardVerticalOffset={headerHeight}
    >
      {scroll ? (
        <ScrollView
          style={styles.fill}
          contentContainerStyle={styles.content}
          keyboardShouldPersistTaps="handled"
          refreshControl={onRefresh ? <RefreshControl refreshing={refreshing} onRefresh={onRefresh} tintColor={colors.primary} /> : undefined}
        >
          {children}
        </ScrollView>
      ) : (
        <View style={styles.fill}>{children}</View>
      )}
      {footer ? <View style={[styles.footer, { paddingBottom: Math.max(insets.bottom, space.md) }]}>{footer}</View> : null}
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1, backgroundColor: colors.background },
  content: { padding: space.md, gap: space.md, flexGrow: 1 },
  footer: { paddingHorizontal: space.md, paddingTop: space.md, gap: space.sm, backgroundColor: colors.surface, borderTopWidth: 1, borderTopColor: colors.outline },
});
