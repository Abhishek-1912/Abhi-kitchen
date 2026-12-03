import { colors, Text } from '@abhikitchen/ui-native';

interface Parts {
  houseNo: string;
  street: string;
  landmark: string | null;
  city: string;
  state: string;
  pincode: string;
}

export const addressLine = (a: Parts) =>
  [a.houseNo, a.street, a.landmark, a.city, a.state, a.pincode].filter(Boolean).join(', ');

export function AddressText({ address }: { address: Parts }) {
  return <Text color={colors.textMuted}>{addressLine(address)}</Text>;
}
