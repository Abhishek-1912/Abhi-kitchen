import type { NativeStackScreenProps } from '@react-navigation/native-stack';
import type { NavigatorScreenParams } from '@react-navigation/native';

export type AuthRoutes = {
  Login: undefined;
  Otp: { phone: string; resendAfterSeconds: number };
};

export type TabRoutes = {
  Dashboard: undefined;
  History: undefined;
  Profile: undefined;
};

type OneJob = { id: string };

export type AppRoutes = {
  Tabs: NavigatorScreenParams<TabRoutes> | undefined;
  NewAssignment: OneJob;
  AssignmentDetail: OneJob;
  Pickup: OneJob;
  Navigation: OneJob;
  LiveTracking: OneJob;
  DeliveryOtp: OneJob;
};

export type AuthProps<R extends keyof AuthRoutes> = NativeStackScreenProps<AuthRoutes, R>;
export type AppProps<R extends keyof AppRoutes> = NativeStackScreenProps<AppRoutes, R>;

declare global {
  namespace ReactNavigation {
    interface RootParamList extends AppRoutes {}
  }
}
