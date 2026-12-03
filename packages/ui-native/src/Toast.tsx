import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { AccessibilityInfo, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Text } from './Text';
import { colors, radius, space } from './theme';

const Context = createContext<(message: string) => void>(() => {});

/** A short message that goes away by itself, for results that need no answer. */
export const useToast = () => useContext(Context);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [shown, setShown] = useState<{ text: string; at: number } | null>(null);
  const insets = useSafeAreaInsets();
  const show = useCallback((text: string) => {
    setShown({ text, at: Date.now() });
    AccessibilityInfo.announceForAccessibility?.(text);
  }, []);
  useEffect(() => {
    if (!shown) return;
    const timer = setTimeout(() => setShown(null), 3500);
    return () => clearTimeout(timer);
  }, [shown]);
  return (
    <Context.Provider value={show}>
      {children}
      {shown ? (
        <View pointerEvents="none" style={[styles.wrap, { top: insets.top + 56 }]}>
          <View style={styles.toast}>
            <Text variant="label" color={colors.onInverse} center>{shown.text}</Text>
          </View>
        </View>
      ) : null}
    </Context.Provider>
  );
}

const styles = StyleSheet.create({
  wrap: { position: 'absolute', left: space.md, right: space.md, alignItems: 'center' },
  toast: { backgroundColor: colors.inverse, borderRadius: radius.md, paddingHorizontal: space.md, paddingVertical: 12 },
});
