const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const IST_OFFSET_MS = 330 * 60_000;

const twelveHour = (hours: number, minutes: number) =>
  `${hours % 12 || 12}:${String(minutes).padStart(2, '0')} ${hours < 12 ? 'am' : 'pm'}`;

/** Kitchen hours, sent as "HH:mm:ss" Indian time. */
export function clockTime(value: string): string {
  const [hours, minutes] = value.split(':').map(Number);
  return twelveHour(hours, minutes);
}

/** India has no daylight saving, so a fixed offset is exact and needs no time zone data on the phone. */
const inIndia = (iso: string) => new Date(new Date(iso).getTime() + IST_OFFSET_MS);

export function dateTime(iso: string): string {
  const d = inIndia(iso);
  return `${d.getUTCDate()} ${MONTHS[d.getUTCMonth()]}, ${twelveHour(d.getUTCHours(), d.getUTCMinutes())}`;
}

export function date(iso: string): string {
  const d = inIndia(iso);
  return `${d.getUTCDate()} ${MONTHS[d.getUTCMonth()]} ${d.getUTCFullYear()}`;
}
