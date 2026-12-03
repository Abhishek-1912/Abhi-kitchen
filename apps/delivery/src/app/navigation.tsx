import { colors, fonts } from '@abhikitchen/ui-native';
import Ionicons from '@expo/vector-icons/Ionicons';
import { createBottomTabNavigator } from '@react-navigation/bottom-tabs';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import type { ComponentProps } from 'react';
import { useLocationSync } from '../components/LocationSharing';
import { AssignmentDetailScreen } from '../features/assignments/AssignmentDetailScreen';
import { NewAssignmentScreen } from '../features/assignments/NewAssignmentScreen';
import { LoginScreen } from '../features/auth/LoginScreen';
import { OtpScreen } from '../features/auth/OtpScreen';
import { DashboardScreen } from '../features/dashboard/DashboardScreen';
import { HistoryScreen } from '../features/history/HistoryScreen';
import { ProfileScreen } from '../features/profile/ProfileScreen';
import { DeliveryOtpScreen } from '../features/trip/DeliveryOtpScreen';
import { LiveTrackingScreen } from '../features/trip/LiveTrackingScreen';
import { NavigationScreen } from '../features/trip/NavigationScreen';
import { PickupScreen } from '../features/trip/PickupScreen';
import type { AppRoutes, AuthRoutes, TabRoutes } from './types';

const header = {
  headerStyle: { backgroundColor: colors.background },
  headerTintColor: colors.text,
  headerTitleStyle: { fontFamily: fonts.bold, fontSize: 18 },
  headerShadowVisible: false,
  contentStyle: { backgroundColor: colors.background },
} as const;

const Auth = createNativeStackNavigator<AuthRoutes>();

export function AuthNavigator() {
  return (
    <Auth.Navigator screenOptions={{ ...header, headerBackButtonDisplayMode: 'minimal' }}>
      <Auth.Screen name="Login" component={LoginScreen} options={{ title: 'Sign in' }} />
      <Auth.Screen name="Otp" component={OtpScreen} options={{ title: 'Verify' }} />
    </Auth.Navigator>
  );
}

const Tab = createBottomTabNavigator<TabRoutes>();
type Icon = ComponentProps<typeof Ionicons>['name'];

const tabIcon = (name: Icon) =>
  function TabIcon({ color, size }: { color: ComponentProps<typeof Ionicons>['color']; size: number }) {
    return <Ionicons name={name} color={color} size={size} />;
  };

function Tabs() {
  return (
    <Tab.Navigator
      screenOptions={{
        headerStyle: { backgroundColor: colors.background },
        headerTitleStyle: { fontFamily: fonts.bold, fontSize: 18, color: colors.text },
        headerShadowVisible: false,
        tabBarActiveTintColor: colors.primary,
        tabBarInactiveTintColor: colors.textMuted,
        tabBarLabelStyle: { fontFamily: fonts.medium },
        sceneStyle: { backgroundColor: colors.background },
      }}
    >
      <Tab.Screen name="Dashboard" component={DashboardScreen} options={{ headerTitle: 'Abhi Kitchen Partner', tabBarIcon: tabIcon('speedometer-outline') }} />
      <Tab.Screen name="History" component={HistoryScreen} options={{ headerTitle: 'Delivery history', tabBarIcon: tabIcon('time-outline') }} />
      <Tab.Screen name="Profile" component={ProfileScreen} options={{ tabBarIcon: tabIcon('person-outline') }} />
    </Tab.Navigator>
  );
}

const Stack = createNativeStackNavigator<AppRoutes>();

export function AppNavigator() {
  useLocationSync();
  return (
    <Stack.Navigator screenOptions={{ ...header, headerBackButtonDisplayMode: 'minimal' }}>
      <Stack.Screen name="Tabs" component={Tabs} options={{ headerShown: false }} />
      <Stack.Screen name="NewAssignment" component={NewAssignmentScreen} options={{ title: 'New delivery' }} />
      <Stack.Screen name="AssignmentDetail" component={AssignmentDetailScreen} options={{ title: 'Delivery details' }} />
      <Stack.Screen name="Pickup" component={PickupScreen} options={{ title: 'Pickup' }} />
      <Stack.Screen name="Navigation" component={NavigationScreen} options={{ title: 'Navigation' }} />
      <Stack.Screen name="LiveTracking" component={LiveTrackingScreen} options={{ title: 'Live tracking' }} />
      <Stack.Screen name="DeliveryOtp" component={DeliveryOtpScreen} options={{ title: 'Delivery code' }} />
    </Stack.Navigator>
  );
}
