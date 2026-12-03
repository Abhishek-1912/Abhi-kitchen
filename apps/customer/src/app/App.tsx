import { keys } from '@abhikitchen/api-client';
import type { SessionStatus } from '@abhikitchen/auth';
import { colors, ConfirmProvider } from '@abhikitchen/ui-native';
import { BricolageGrotesque_700Bold } from '@expo-google-fonts/bricolage-grotesque/700Bold';
import { JetBrainsMono_500Medium } from '@expo-google-fonts/jetbrains-mono/500Medium';
import { PlusJakartaSans_400Regular } from '@expo-google-fonts/plus-jakarta-sans/400Regular';
import { PlusJakartaSans_600SemiBold } from '@expo-google-fonts/plus-jakarta-sans/600SemiBold';
import { PlusJakartaSans_700Bold } from '@expo-google-fonts/plus-jakarta-sans/700Bold';
import { DefaultTheme, NavigationContainer } from '@react-navigation/native';
import { focusManager, QueryClientProvider } from '@tanstack/react-query';
import { useFonts } from 'expo-font';
import * as SplashScreen from 'expo-splash-screen';
import { StatusBar } from 'expo-status-bar';
import { useEffect, useState, useSyncExternalStore } from 'react';
import { AppState, Platform } from 'react-native';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { ToastProvider } from '../components/Toast';
import { SplashScreen as Splash } from '../features/auth/SplashScreen';
import { queryClient, session } from '../services/api';
import { CheckoutProvider } from './checkout';
import { AppNavigator, AuthNavigator } from './navigation';

void SplashScreen.preventAutoHideAsync();

// Fresh data when the customer comes back to the app.
if (Platform.OS !== 'web') {
  AppState.addEventListener('change', (state) => focusManager.setFocused(state === 'active'));
}

// Nothing of one customer's may be left behind for the next person to sign in on this phone.
session.subscribe((status) => {
  if (status === 'signedOut') queryClient.removeQueries({ queryKey: keys.mine });
});

const theme = { ...DefaultTheme, colors: { ...DefaultTheme.colors, primary: colors.primary, background: colors.background, card: colors.surface, text: colors.text, border: colors.outline } };

const useSessionStatus = (): SessionStatus => useSyncExternalStore(session.subscribe, session.status);

function Root() {
  const status = useSessionStatus();
  // The checks after the first are not worth a full splash screen again.
  const [opened, setOpened] = useState(false);
  useEffect(() => {
    void session.restore();
  }, []);
  useEffect(() => {
    if (status === 'signedIn' || status === 'signedOut') setOpened(true);
  }, [status]);

  if (status === 'unreachable' || (status === 'restoring' && !opened)) {
    return <Splash unreachable={status === 'unreachable'} onRetry={() => void session.restore()} onSignOut={() => void session.end()} />;
  }
  return (
    <NavigationContainer theme={theme} key={status}>
      {status === 'signedIn' ? (
        <CheckoutProvider>
          <AppNavigator />
        </CheckoutProvider>
      ) : (
        <AuthNavigator />
      )}
    </NavigationContainer>
  );
}

export default function App() {
  const [loaded, failed] = useFonts({
    BricolageGrotesque_700Bold,
    PlusJakartaSans_400Regular,
    PlusJakartaSans_600SemiBold,
    PlusJakartaSans_700Bold,
    JetBrainsMono_500Medium,
  });
  // A missing font falls back to the system one; it is no reason to keep the customer waiting.
  const ready = loaded || !!failed;
  useEffect(() => {
    if (ready) void SplashScreen.hideAsync();
  }, [ready]);
  if (!ready) return null;

  return (
    <SafeAreaProvider>
      <QueryClientProvider client={queryClient}>
        <ToastProvider>
          <ConfirmProvider>
            <Root />
            <StatusBar style="dark" />
          </ConfirmProvider>
        </ToastProvider>
      </QueryClientProvider>
    </SafeAreaProvider>
  );
}
