import { createApiClient, useHealth } from '@abhikitchen/api-client';
import { ConnectionScreen } from '@abhikitchen/ui-native';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { StatusBar } from 'expo-status-bar';
import { Platform } from 'react-native';

// The Android emulator reaches this computer at 10.0.2.2. A real phone needs EXPO_PUBLIC_API_URL.
const localApi = Platform.OS === 'android' ? 'http://10.0.2.2:8095' : 'http://localhost:8095';
const api = createApiClient(process.env.EXPO_PUBLIC_API_URL ?? localApi);
const queryClient = new QueryClient();

function SetupStatus() {
  const health = useHealth(api);
  const connection = health.isPending ? 'checking' : health.data?.status === 'UP' ? 'connected' : 'offline';
  return <ConnectionScreen title="Abhi Kitchen Partner" connection={connection} />;
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <SetupStatus />
      <StatusBar style="dark" />
    </QueryClientProvider>
  );
}
