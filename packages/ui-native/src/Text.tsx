import { Text as NativeText, type TextProps } from 'react-native';
import { colors, fonts } from './theme';

const VARIANTS = {
  display: { fontFamily: fonts.display, fontSize: 28, lineHeight: 34 },
  headline: { fontFamily: fonts.display, fontSize: 22, lineHeight: 28 },
  section: { fontFamily: fonts.bold, fontSize: 18, lineHeight: 24 },
  title: { fontFamily: fonts.medium, fontSize: 16, lineHeight: 22 },
  body: { fontFamily: fonts.body, fontSize: 15, lineHeight: 22 },
  label: { fontFamily: fonts.medium, fontSize: 14, lineHeight: 20 },
  small: { fontFamily: fonts.body, fontSize: 13, lineHeight: 18 },
  price: { fontFamily: fonts.mono, fontSize: 15, lineHeight: 20 },
} as const;

export interface AppTextProps extends TextProps {
  variant?: keyof typeof VARIANTS;
  color?: string;
  center?: boolean;
}

export function Text({ variant = 'body', color = colors.text, center, style, ...rest }: AppTextProps) {
  const heading = variant === 'display' || variant === 'headline' || variant === 'section';
  return (
    <NativeText
      accessibilityRole={heading ? 'header' : undefined}
      {...rest}
      style={[VARIANTS[variant], { color }, center && { textAlign: 'center' }, style]}
    />
  );
}
