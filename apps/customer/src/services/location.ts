import * as Location from 'expo-location';
import { Platform } from 'react-native';

export interface Found {
  latitude: number;
  longitude: number;
  street?: string;
  city?: string;
  state?: string;
  pincode?: string;
}

const round = (value: number) => Math.round(value * 1e6) / 1e6;

/** Asks for permission only when the customer sets an address on the map, never before (PRD 17.2). */
export async function currentLocation(): Promise<Found> {
  const permission = await Location.requestForegroundPermissionsAsync();
  if (!permission.granted) {
    // On Android the typed address cannot be looked up without the same permission.
    const next = Platform.OS === 'android' ? 'Turn it on in your phone’s settings, then try again.' : 'Turn it on in Settings, or save the typed address.';
    throw new Error(`Location permission is off. ${next}`);
  }
  const { coords } = await Location.getCurrentPositionAsync({ accuracy: Location.Accuracy.Balanced });
  const point: Found = { latitude: round(coords.latitude), longitude: round(coords.longitude) };
  // Filling in the street is a convenience; the position alone is enough.
  const [place] = await Location.reverseGeocodeAsync(coords).catch(() => []);
  return {
    ...point,
    street: [place?.name, place?.street].filter((part, i, all) => part && all.indexOf(part) === i).join(', ') || undefined,
    city: place?.city ?? undefined,
    state: place?.region ?? undefined,
    pincode: place?.postalCode ?? undefined,
  };
}

/** Finds a typed address using the phone's own geocoder. No paid map service is involved. */
export async function locateAddress(text: string): Promise<{ latitude: number; longitude: number } | null> {
  // Android's geocoder refuses to work without location permission. iOS's does not need it.
  if (Platform.OS === 'android') {
    const permission = await Location.requestForegroundPermissionsAsync();
    if (!permission.granted) throw new Error('Android needs location permission to look up a typed address. Allow location for Abhi Kitchen in your phone’s settings, then try again.');
  }
  try {
    const [match] = await Location.geocodeAsync(text);
    return match ? { latitude: round(match.latitude), longitude: round(match.longitude) } : null;
  } catch {
    return null;
  }
}
