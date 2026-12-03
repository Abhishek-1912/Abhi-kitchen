/** Light colours from the "Saffron & Terracotta" design export, with a pure white page. Final branding is still to be approved (D5). */
export const colors = {
  primary: '#B8290C',
  onPrimary: '#FFFFFF',
  primarySoft: '#FFEAE4',
  accent: '#895100',
  accentSoft: '#F5F5F5',
  onAccentSoft: '#181512',
  info: '#005283',
  infoSoft: '#D4E7FF',
  background: '#FFFFFF',
  surface: '#FFFFFF',
  surfaceMuted: '#F5F5F5',
  inverse: '#181512',
  onInverse: '#FAF8F5',
  text: '#181512',
  textMuted: '#5C433D',
  outline: '#E6DCD6',
  outlineStrong: '#8D716A',
  success: '#166534',
  successSoft: '#DCF5E3',
  error: '#BA1A1A',
  errorSoft: '#FFDAD6',
  veg: '#15803D',
  nonVeg: '#B91C1C',
} as const;

export const space = { xs: 4, sm: 8, md: 16, lg: 24, xl: 32 } as const;
export const radius = { sm: 8, md: 12, lg: 16, xl: 24, full: 999 } as const;

/** Font family names; the app loads the files under these names before showing any screen. */
export const fonts = {
  display: 'BricolageGrotesque_700Bold',
  body: 'PlusJakartaSans_400Regular',
  medium: 'PlusJakartaSans_600SemiBold',
  bold: 'PlusJakartaSans_700Bold',
  mono: 'JetBrainsMono_500Medium',
} as const;
