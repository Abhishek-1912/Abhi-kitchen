/** Formats an amount the server sent, such as "1240.50". Text only: the app never does arithmetic on money. */
export function rupees(amount: string | null | undefined): string {
  if (amount == null || amount === '') return '—';
  const [whole, paise = '00'] = amount.split('.');
  const last = whole.slice(-3);
  const rest = whole.slice(0, -3).replace(/\B(?=(\d{2})+(?!\d))/g, ',');
  return `₹${rest ? `${rest},` : ''}${last}${/^0*$/.test(paise) ? '' : `.${paise}`}`;
}

export const isZero = (amount: string) => Number(amount) === 0;
