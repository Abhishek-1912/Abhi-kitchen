import Constants, { ExecutionEnvironment } from 'expo-constants';
import { useEffect, useRef } from 'react';
import { Platform, StyleSheet, View } from 'react-native';
import MapView, { Marker } from 'react-native-maps';
import { Text } from './Text';
import { colors, radius, space } from './theme';

/**
 * iOS draws Apple Maps with no key. Android needs a Google Maps key, and without one the map view
 * stops the app, so it is left out until the key is configured (Expo Go brings its own).
 */
export const mapsAvailable =
  Platform.OS !== 'android' ||
  Constants.executionEnvironment === ExecutionEnvironment.StoreClient ||
  Constants.expoConfig?.extra?.androidMaps === true;

export interface Pin {
  id: 'kitchen' | 'home' | 'rider';
  latitude: number;
  longitude: number;
  title: string;
}

const PIN_COLORS = { kitchen: colors.accent, home: colors.primary, rider: colors.info };
const MIN_SPAN = 0.006;

function regionAround(pins: Pin[]) {
  const lats = pins.map((p) => p.latitude);
  const lngs = pins.map((p) => p.longitude);
  const middle = (values: number[]) => (Math.min(...values) + Math.max(...values)) / 2;
  const span = (values: number[]) => Math.max((Math.max(...values) - Math.min(...values)) * 1.5, MIN_SPAN);
  return { latitude: middle(lats), longitude: middle(lngs), latitudeDelta: span(lats), longitudeDelta: span(lngs) };
}

export function PinMap({ pins, height = 220, onMove }: { pins: Pin[]; height?: number; onMove?(point: { latitude: number; longitude: number }): void }) {
  const map = useRef<MapView>(null);
  const stamp = pins.map((p) => `${p.latitude},${p.longitude}`).join(';');
  useEffect(() => {
    if (pins.length) map.current?.animateToRegion(regionAround(pins), 400);
    // `stamp` stands for the pins, which are rebuilt on every render.
  }, [stamp]);

  if (!pins.length) return null;
  if (!mapsAvailable) {
    return (
      <View style={styles.none}>
        <Text variant="small" color={colors.textMuted} center>The map is not set up on this Android build yet.</Text>
      </View>
    );
  }
  return (
    <MapView ref={map} style={[styles.map, { height }]} initialRegion={regionAround(pins)}>
      {pins.map((pin) => (
        <Marker
          key={pin.id}
          coordinate={pin}
          title={pin.title}
          pinColor={PIN_COLORS[pin.id]}
          draggable={!!onMove}
          onDragEnd={(e) => onMove?.(e.nativeEvent.coordinate)}
        />
      ))}
    </MapView>
  );
}

const styles = StyleSheet.create({
  map: { width: '100%', borderRadius: radius.md },
  none: { padding: space.md, borderRadius: radius.md, backgroundColor: colors.surfaceMuted },
});
