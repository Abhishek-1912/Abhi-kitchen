export type Grouping = 'day' | 'week' | 'month';

const parse = (day: string) => new Date(`${day}T00:00:00Z`);
const format = (moment: Date) => moment.toISOString().slice(0, 10);

/** The first day of the day, week (Monday) or month that holds `day`. */
function truncate(day: string, by: Grouping) {
  const d = parse(day);
  if (by === 'week') d.setUTCDate(d.getUTCDate() - ((d.getUTCDay() + 6) % 7));
  if (by === 'month') d.setUTCDate(1);
  return d;
}

/** The server leaves out stretches with no orders; a chart has to show them as empty. */
export function bucketStarts(from: string, to: string, by: Grouping): string[] {
  const end = parse(to);
  const starts: string[] = [];
  for (const d = truncate(from, by); d <= end; by === 'month' ? d.setUTCMonth(d.getUTCMonth() + 1) : d.setUTCDate(d.getUTCDate() + (by === 'week' ? 7 : 1))) {
    starts.push(format(d));
  }
  return starts;
}

export function niceMax(highest: number): number {
  if (highest <= 1) return 1;
  const scale = 10 ** Math.floor(Math.log10(highest));
  return [1, 2, 4, 5, 10].map((step) => step * scale).find((top) => top >= highest)!;
}
