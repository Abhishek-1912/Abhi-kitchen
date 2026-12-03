import type { ContactChannel } from '@abhikitchen/api-client';
import type { NativeStackScreenProps } from '@react-navigation/native-stack';
import type { NavigatorScreenParams } from '@react-navigation/native';

export type AuthRoutes = {
  Login: undefined;
  Otp: { channel: ContactChannel; destination: string; resendAfterSeconds: number };
  Register: { channel: ContactChannel; destination: string; registrationToken: string };
};

export type TabRoutes = {
  Home: undefined;
  Orders: undefined;
  Offers: undefined;
  Profile: undefined;
};

export type AppRoutes = {
  Tabs: NavigatorScreenParams<TabRoutes> | undefined;
  Categories: undefined;
  FoodList: { categoryId?: string; search?: boolean } | undefined;
  FoodDetail: { id: string; lineId?: string };
  Cart: undefined;
  Addresses: { select?: boolean } | undefined;
  AddressForm: { id?: string } | undefined;
  Checkout: undefined;
  Payment: undefined;
  OrderConfirmation: { orderId: string };
  OrderDetail: { orderId: string };
  Tracking: { orderId: string };
  Review: { orderId: string; orderNumber: string };
  MyReviews: undefined;
  Notifications: undefined;
  EditProfile: undefined;
};

export type AuthProps<R extends keyof AuthRoutes> = NativeStackScreenProps<AuthRoutes, R>;
export type AppProps<R extends keyof AppRoutes> = NativeStackScreenProps<AppRoutes, R>;

declare global {
  namespace ReactNavigation {
    interface RootParamList extends AppRoutes {}
  }
}
