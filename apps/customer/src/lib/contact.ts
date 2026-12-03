import type { ContactChannel } from '@abhikitchen/api-client';

/** The ten digits of an Indian mobile number, however it was typed. */
export const normaliseMobile = (input: string) => input.replace(/[\s-]/g, '').replace(/^\+?91(?=\d{10}$)/, '');

/** A quick check before asking the server, which has the final say. */
export function contactProblem(channel: ContactChannel, value: string): string | null {
  if (channel === 'MOBILE') {
    return /^[6-9]\d{9}$/.test(normaliseMobile(value)) ? null : 'Enter a 10-digit Indian mobile number';
  }
  return /^[^@\s,;<>"]+@[^@\s,;<>"]+\.[^@\s,;<>"]{2,}$/.test(value.trim()) ? null : 'Enter a valid email address';
}
