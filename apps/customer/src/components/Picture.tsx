import { colors, radius, Text } from '@abhikitchen/ui-native';
import { useState } from 'react';
import { Image, View, type ImageStyle, type StyleProp } from 'react-native';

/** A dish or banner picture, with its initial standing in when there is none or it will not load. */
export function Picture({ uri, name, style }: { uri: string | null; name: string; style: StyleProp<ImageStyle> }) {
  const [failed, setFailed] = useState<string | null>(null);
  if (!uri || failed === uri) {
    return (
      <View style={[{ backgroundColor: colors.primarySoft, borderRadius: radius.sm, alignItems: 'center', justifyContent: 'center' }, style]}>
        <Text variant="headline" color={colors.primary} accessibilityElementsHidden>{name.charAt(0).toUpperCase()}</Text>
      </View>
    );
  }
  return <Image source={{ uri }} onError={() => setFailed(uri)} style={[{ borderRadius: radius.sm }, style]} accessibilityLabel={name} />;
}
