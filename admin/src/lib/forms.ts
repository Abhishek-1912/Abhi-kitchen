const IST_OFFSET_MS = 330 * 60_000;

const inIndia = (moment: Date) => new Date(moment.getTime() + IST_OFFSET_MS);

/** For a `datetime-local` box, which holds a time with no zone: the kitchen's is always India's. */
export const toIstInput = (iso: string) => inIndia(new Date(iso)).toISOString().slice(0, 16);
export const fromIstInput = (local: string) => new Date(`${local}:00+05:30`).toISOString();

/** The Indian calendar day `offset` days from now, as yyyy-mm-dd. */
export const istDay = (offset = 0, now = new Date()) => inIndia(new Date(now.getTime() + offset * 86_400_000)).toISOString().slice(0, 10);

/** Money is sent as typed text, so it is only checked here, never calculated with. */
export const isAmount = (value: string) => /^\d{1,8}(\.\d{1,2})?$/.test(value);
