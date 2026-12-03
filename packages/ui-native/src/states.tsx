import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react';
import { ActivityIndicator, Modal, StyleSheet, View } from 'react-native';
import { Button } from './controls';
import { Text } from './Text';
import { colors, radius, space } from './theme';

export function Loading({ label = 'Loading…' }: { label?: string }) {
  return (
    <View style={styles.state} accessibilityLiveRegion="polite">
      <ActivityIndicator size="large" color={colors.primary} />
      <Text color={colors.textMuted}>{label}</Text>
    </View>
  );
}

export function EmptyState({ title, message, action, onAction }: { title: string; message?: string; action?: string; onAction?(): void }) {
  return (
    <View style={styles.state}>
      <Text variant="section" center>{title}</Text>
      {message ? <Text color={colors.textMuted} center>{message}</Text> : null}
      {action && onAction ? <Button title={action} onPress={onAction} /> : null}
    </View>
  );
}

export function ErrorState({ message, onRetry }: { message: string; onRetry?(): void }) {
  return <EmptyState title="That did not work" message={message} action={onRetry ? 'Try again' : undefined} onAction={onRetry} />;
}

export interface Question {
  title: string;
  message?: string;
  confirm: string;
  cancel?: string;
  destructive?: boolean;
}

type Ask = (question: Question) => Promise<boolean>;

const ConfirmContext = createContext<Ask>(() => Promise.resolve(false));

/** Asks before something that cannot be taken back, the same way on Android and iOS (PRD 15.5). */
export const useConfirm = () => useContext(ConfirmContext);

export function ConfirmProvider({ children }: { children: ReactNode }) {
  const [open, setOpen] = useState<{ question: Question; answer(yes: boolean): void } | null>(null);
  const ask = useCallback<Ask>(
    (question) =>
      new Promise((resolve) => {
        setOpen({ question, answer: (yes) => { setOpen(null); resolve(yes); } });
      }),
    [],
  );
  const dialog = useMemo(() => {
    if (!open) return null;
    const { question, answer } = open;
    return (
      <Modal transparent animationType="fade" onRequestClose={() => answer(false)}>
        <View style={styles.scrim}>
          <View style={styles.dialog} accessibilityViewIsModal>
            <Text variant="section">{question.title}</Text>
            {question.message ? <Text color={colors.textMuted}>{question.message}</Text> : null}
            <Button title={question.confirm} kind={question.destructive ? 'danger' : 'primary'} onPress={() => answer(true)} />
            <Button title={question.cancel ?? 'Go back'} kind="text" onPress={() => answer(false)} />
          </View>
        </View>
      </Modal>
    );
  }, [open]);
  return (
    <ConfirmContext.Provider value={ask}>
      {children}
      {dialog}
    </ConfirmContext.Provider>
  );
}

const styles = StyleSheet.create({
  state: { flex: 1, alignItems: 'center', justifyContent: 'center', gap: 12, padding: space.xl, minHeight: 200 },
  scrim: { flex: 1, backgroundColor: 'rgba(24,21,18,0.55)', justifyContent: 'center', padding: space.lg },
  dialog: { backgroundColor: colors.surface, borderRadius: radius.lg, padding: space.lg, gap: 12 },
});
