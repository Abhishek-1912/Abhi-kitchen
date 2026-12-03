import type { Offer, PublicSettings } from '@abhikitchen/api-client';
import { isZero, rupees } from './money';
import { clockTime } from './time';

export function offerSummary(offer: Offer): string {
  let text =
    offer.discountType === 'PERCENTAGE'
      ? `${Number(offer.discountValue)}% off`
      : `${rupees(offer.discountValue)} off`;
  if (offer.discountType === 'PERCENTAGE' && offer.maxDiscount) text += ` up to ${rupees(offer.maxDiscount)}`;
  if (offer.minOrderAmount && !isZero(offer.minOrderAmount)) text += ` on orders above ${rupees(offer.minOrderAmount)}`;
  return text;
}

export function kitchenNotice(settings: PublicSettings): string | null {
  if (!settings.configured) return 'The kitchen is not taking orders yet.';
  if (settings.open) return null;
  if (settings.temporarilyClosed) return 'The kitchen is closed for now.';
  if (!settings.openingTime || !settings.closingTime) return 'The kitchen is closed.';
  return `The kitchen is closed. Open ${clockTime(settings.openingTime)} to ${clockTime(settings.closingTime)}.`;
}
