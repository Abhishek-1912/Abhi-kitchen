import type { Payment, PaymentMethod } from '@abhikitchen/api-client';
import { rupees } from './money';

const METHODS: Record<PaymentMethod, string> = { COD: 'Cash on delivery', UPI: 'UPI', CARD: 'Card' };

export function paymentSummary(method: PaymentMethod, payment: Payment | null) {
  return { method: METHODS[method], state: state(payment) };
}

function state(payment: Payment | null): string {
  if (!payment) return 'No payment recorded';
  const amount = rupees(payment.amount);
  if (payment.status === 'REFUND_PENDING') return `${amount} refund in progress`;
  if (payment.status === 'REFUNDED') return `${amount} refunded`;
  if (payment.codStatus === 'COLLECTED' || payment.codStatus === 'RECONCILED' || payment.status === 'CAPTURED') return `${amount} paid`;
  if (payment.status === 'FAILED') return 'Nothing to pay';
  return payment.method === 'COD' ? `${amount} to be paid at your door` : `${amount} payment pending`;
}
