import { describe, expect, it } from 'vitest';
import type { Payment } from '@abhikitchen/api-client';
import { paymentSummary } from './payment';

const cash: Payment = { id: 'p', orderId: 'o', provider: 'COD', method: 'COD', amount: '250.00', status: 'INITIATED', codStatus: 'PENDING', createdAt: '2026-12-03T00:00:00Z' };

describe('payment information', () => {
  it('says cash is still to be paid', () => {
    expect(paymentSummary('COD', cash)).toEqual({ method: 'Cash on delivery', state: '₹250 to be paid at your door' });
  });
  it('says cash has been collected, whether or not the books are reconciled', () => {
    expect(paymentSummary('COD', { ...cash, codStatus: 'COLLECTED', status: 'CAPTURED' }).state).toBe('₹250 paid');
    expect(paymentSummary('COD', { ...cash, codStatus: 'RECONCILED', status: 'CAPTURED' }).state).toBe('₹250 paid');
  });
  it('promises nothing on an order that ended without payment', () => {
    expect(paymentSummary('COD', { ...cash, status: 'FAILED' }).state).toBe('Nothing to pay');
  });
  it('shows refunds', () => {
    expect(paymentSummary('UPI', { ...cash, method: 'UPI', codStatus: null, status: 'REFUND_PENDING' }).state).toBe('₹250 refund in progress');
  });
});
