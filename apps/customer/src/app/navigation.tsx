import { colors, fonts } from '@abhikitchen/ui-native';
import Ionicons from '@expo/vector-icons/Ionicons';
import { createBottomTabNavigator } from '@react-navigation/bottom-tabs';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import type { ComponentProps } from 'react';
import { AddressFormScreen } from '../features/address/AddressFormScreen';
import { AddressListScreen } from '../features/address/AddressListScreen';
import { LoginScreen } from '../features/auth/LoginScreen';
import { OtpScreen } from '../features/auth/OtpScreen';
import { RegisterScreen } from '../features/auth/RegisterScreen';
import { CartScreen } from '../features/cart/CartScreen';
import { CheckoutScreen } from '../features/checkout/CheckoutScreen';
import { OrderConfirmationScreen } from '../features/checkout/OrderConfirmationScreen';
import { PaymentScreen } from '../features/checkout/PaymentScreen';
import { HomeScreen } from '../features/home/HomeScreen';
import { CategoriesScreen } from '../features/menu/CategoriesScreen';
import { FoodDetailScreen } from '../features/menu/FoodDetailScreen';
import { FoodListScreen } from '../features/menu/FoodListScreen';
import { OffersScreen } from '../features/offers/OffersScreen';
import { OrderDetailScreen } from '../features/orders/OrderDetailScreen';
import { OrderHistoryScreen } from '../features/orders/OrderHistoryScreen';
import { TrackingScreen } from '../features/orders/TrackingScreen';
import { EditProfileScreen } from '../features/profile/EditProfileScreen';
import { NotificationsScreen } from '../features/profile/NotificationsScreen';
import { ProfileScreen } from '../features/profile/ProfileScreen';
import { MyReviewsScreen } from '../features/reviews/MyReviewsScreen';
import { ReviewScreen } from '../features/reviews/ReviewScreen';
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
      <Auth.Screen name="Register" component={RegisterScreen} options={{ title: 'New account' }} />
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
      <Tab.Screen name="Home" component={HomeScreen} options={{ headerShown: false, tabBarIcon: tabIcon('home-outline') }} />
      <Tab.Screen name="Offers" component={OffersScreen} options={{ title: 'Offers', headerTitle: 'Offers and coupons', tabBarIcon: tabIcon('pricetag-outline') }} />
      <Tab.Screen name="Orders" component={OrderHistoryScreen} options={{ title: 'Orders', headerTitle: 'Your orders', tabBarIcon: tabIcon('receipt-outline') }} />
      <Tab.Screen name="Profile" component={ProfileScreen} options={{ tabBarIcon: tabIcon('person-outline') }} />
    </Tab.Navigator>
  );
}

const Stack = createNativeStackNavigator<AppRoutes>();

export function AppNavigator() {
  return (
    <Stack.Navigator screenOptions={{ ...header, headerBackButtonDisplayMode: 'minimal' }}>
      <Stack.Screen name="Tabs" component={Tabs} options={{ headerShown: false, title: 'Home' }} />
      <Stack.Screen name="Categories" component={CategoriesScreen} />
      <Stack.Screen name="FoodList" component={FoodListScreen} options={{ title: 'Menu' }} />
      <Stack.Screen name="FoodDetail" component={FoodDetailScreen} options={{ title: 'Dish' }} />
      <Stack.Screen name="Cart" component={CartScreen} options={{ title: 'Your cart' }} />
      <Stack.Screen name="Addresses" component={AddressListScreen} options={{ title: 'Delivery address' }} />
      <Stack.Screen name="AddressForm" component={AddressFormScreen} options={({ route }) => ({ title: route.params?.id ? 'Edit address' : 'New address' })} />
      <Stack.Screen name="Checkout" component={CheckoutScreen} />
      <Stack.Screen name="Payment" component={PaymentScreen} />
      <Stack.Screen name="OrderConfirmation" component={OrderConfirmationScreen} options={{ title: 'Order placed', headerBackVisible: false }} />
      <Stack.Screen name="OrderDetail" component={OrderDetailScreen} options={{ title: 'Order details' }} />
      <Stack.Screen name="Tracking" component={TrackingScreen} options={{ title: 'Live tracking' }} />
      <Stack.Screen name="Review" component={ReviewScreen} options={{ title: 'Rate your order' }} />
      <Stack.Screen name="MyReviews" component={MyReviewsScreen} options={{ title: 'My reviews' }} />
      <Stack.Screen name="Notifications" component={NotificationsScreen} />
      <Stack.Screen name="EditProfile" component={EditProfileScreen} options={{ title: 'Edit profile' }} />
    </Stack.Navigator>
  );
}
