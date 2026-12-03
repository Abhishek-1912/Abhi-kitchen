import { Card, PriceRow, Text } from '@abhikitchen/ui-native';
import { isZero, rupees } from '../lib/money';

interface Bill {
  subtotal: string;
  discount: string;
  tax: string;
  deliveryFee: string;
  total: string;
}

/** Every charge shown separately, exactly as the server worked it out (PRD 16.2). */
export function BillCard({ bill, couponCode }: { bill: Bill; couponCode?: string | null }) {
  return (
    <Card>
      <Text variant="section">Bill summary</Text>
      <PriceRow label="Subtotal" value={rupees(bill.subtotal)} />
      {!isZero(bill.discount) ? <PriceRow label={couponCode ? `Discount (${couponCode})` : 'Discount'} value={`−${rupees(bill.discount)}`} positive /> : null}
      <PriceRow label="Taxes" value={rupees(bill.tax)} />
      <PriceRow label="Delivery fee" value={isZero(bill.deliveryFee) ? 'Free' : rupees(bill.deliveryFee)} />
      <PriceRow label="To pay" value={rupees(bill.total)} strong />
    </Card>
  );
}
