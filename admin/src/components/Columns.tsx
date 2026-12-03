import { useState } from 'react';
import { niceMax } from '../lib/series';

export interface Column {
  key: string;
  label: string;
  value: number;
  /** The value as read out, such as "₹1,240". */
  text: string;
}

/**
 * One series of columns over time, so no legend: the heading above names it. The value under the pointer or the
 * keyboard is read out above the plot, and every figure is also in a table on the same page.
 */
export function Columns({ title, columns, axis }: { title: string; columns: Column[]; axis(value: number): string }) {
  const [at, setAt] = useState<number | null>(null);
  const top = niceMax(Math.max(0, ...columns.map((c) => c.value)));
  const shown = at === null ? undefined : columns[at];
  return (
    <figure className="card chart">
      <figcaption className="row between">
        <h3>{title}</h3>
        <span className="small muted num" aria-live="polite">{shown ? `${shown.label}: ${shown.text}` : ' '}</span>
      </figcaption>
      <div className="plot">
        <div className="ticks small muted num" aria-hidden="true"><span>{axis(top)}</span><span>{axis(0)}</span></div>
        <div className="bars" onMouseLeave={() => setAt(null)}>
          {columns.map((c, i) => (
            <button key={c.key} type="button" aria-label={`${c.label}: ${c.text}`} title={`${c.label}: ${c.text}`} onMouseEnter={() => setAt(i)} onFocus={() => setAt(i)} onBlur={() => setAt(null)}>
              {c.value > 0 ? <span style={{ height: `${(c.value / top) * 100}%` }} /> : null}
            </button>
          ))}
        </div>
      </div>
      <div className="row between small muted" aria-hidden="true"><span>{columns[0]?.label}</span><span>{columns.length > 1 ? columns[columns.length - 1].label : null}</span></div>
    </figure>
  );
}
