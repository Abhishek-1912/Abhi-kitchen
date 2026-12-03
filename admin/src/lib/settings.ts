import type { KitchenSettings } from '@abhikitchen/api-client';

const NUMBERS = ['kitchenLatitude', 'kitchenLongitude', 'serviceRadiusKm', 'minOrderValue', 'deliveryCharge', 'taxRate'] as const;

const text = (value: string | number | null | undefined) => (value == null ? '' : String(value));
const orNull = (value: string) => value.trim() || null;

/** The settings as the form holds them: everything typed is text. */
export function toSettingsDraft(saved: KitchenSettings | null) {
  const numbers = Object.fromEntries(NUMBERS.map((key) => [key, text(saved?.[key])])) as Record<(typeof NUMBERS)[number], string>;
  return {
    ...numbers,
    openingTime: saved?.openingTime.slice(0, 5) ?? '',
    closingTime: saved?.closingTime.slice(0, 5) ?? '',
    temporarilyClosed: saved?.temporarilyClosed ?? false,
    avgPrepTimeMin: text(saved?.avgPrepTimeMin),
    freeDeliveryThreshold: text(saved?.freeDeliveryThreshold),
    supportPhone: saved?.supportPhone ?? '',
    supportEmail: saved?.supportEmail ?? '',
  };
}

export function toSettings(draft: ReturnType<typeof toSettingsDraft>): KitchenSettings {
  return {
    ...draft,
    avgPrepTimeMin: Number(draft.avgPrepTimeMin),
    freeDeliveryThreshold: orNull(draft.freeDeliveryThreshold),
    supportPhone: orNull(draft.supportPhone),
    supportEmail: orNull(draft.supportEmail),
  };
}
