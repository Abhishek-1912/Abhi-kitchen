import { useMutation, useQueryClient, type UseQueryResult } from '@tanstack/react-query';
import { createContext, useCallback, useContext, useEffect, useId, useRef, useState, type InputHTMLAttributes, type ReactNode } from 'react';
import { errorMessage } from '../lib/api';
import type { Tone } from '../lib/labels';

export function PageHeader({ title, subtitle, children }: { title: string; subtitle?: string; children?: ReactNode }) {
  useEffect(() => {
    document.title = `${title} · Abhi Kitchen Admin`;
  }, [title]);
  return (
    <header className="row between">
      <div>
        <h1>{title}</h1>
        {subtitle ? <p className="muted">{subtitle}</p> : null}
      </div>
      {children ? <div className="row">{children}</div> : null}
    </header>
  );
}

/** Loading, failure with another try, and then the content (PRD 15.5). */
export function Load<T>({ query, children }: { query: UseQueryResult<T>; children(data: T): ReactNode }) {
  if (query.data !== undefined) {
    return (
      <>
        {query.error ? <Notice tone="stopped">Not up to date: {errorMessage(query.error)}</Notice> : null}
        {children(query.data)}
      </>
    );
  }
  if (query.error) {
    return (
      <div className="empty stack">
        <p role="alert">{errorMessage(query.error)}</p>
        <div><button className="btn secondary" onClick={() => void query.refetch()}>Try again</button></div>
      </div>
    );
  }
  return <p className="muted" role="status">Loading…</p>;
}

export function Empty({ title, message }: { title: string; message?: string }) {
  return (
    <div className="empty">
      <h3>{title}</h3>
      {message ? <p className="muted">{message}</p> : null}
    </div>
  );
}

export const Badge = ({ label, tone = 'neutral' }: { label: string; tone?: Tone }) => <span className={`badge ${tone}`}>{label}</span>;

export const Notice = ({ tone, children }: { tone?: 'stopped' | 'success'; children: ReactNode }) => (
  <div className={`notice ${tone ?? ''}`} role={tone === 'stopped' ? 'alert' : 'status'}>{children}</div>
);

export const VegMark = ({ veg }: { veg: boolean }) => <span className={veg ? 'mark veg' : 'mark'} role="img" aria-label={veg ? 'Vegetarian' : 'Non-vegetarian'} />;

export function Table({ columns, children }: { columns: (string | { label: string; right?: boolean })[]; children: ReactNode }) {
  return (
    <div className="table">
      <table>
        <thead>
          <tr>{columns.map((c, i) => (typeof c === 'string' ? <th key={i}>{c}</th> : <th key={i} className={c.right ? 'right' : undefined}>{c.label}</th>))}</tr>
        </thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  );
}

export function Pager({ page, size, total, onPage }: { page: number; size: number; total: number; onPage(page: number): void }) {
  const pages = Math.max(1, Math.ceil(total / size));
  if (pages === 1) return null;
  return (
    <div className="row">
      <button className="btn quiet small" disabled={page === 0} onClick={() => onPage(page - 1)}>Previous</button>
      <span className="muted small">Page {page + 1} of {pages}</span>
      <button className="btn quiet small" disabled={page + 1 >= pages} onClick={() => onPage(page + 1)}>Next</button>
    </div>
  );
}

type InputProps = Omit<InputHTMLAttributes<HTMLInputElement>, 'onChange' | 'value'> & {
  label: string;
  value: string;
  onChange(value: string): void;
  error?: string;
  hint?: string;
};

export function Input({ label, value, onChange, error, hint, ...rest }: InputProps) {
  const note = useId();
  return (
    <label className="field">
      {label}
      <input {...rest} value={value} onChange={(e) => onChange(e.target.value)} aria-invalid={!!error} aria-describedby={error || hint ? note : undefined} />
      {error ? <span id={note} className="problem">{error}</span> : hint ? <span id={note} className="hint">{hint}</span> : null}
    </label>
  );
}

export function Select({ label, value, onChange, children, error }: { label: string; value: string; onChange(value: string): void; children: ReactNode; error?: string }) {
  return (
    <label className="field">
      {label}
      <select value={value} onChange={(e) => onChange(e.target.value)}>{children}</select>
      {error ? <span className="problem">{error}</span> : null}
    </label>
  );
}

export function Check({ label, checked, onChange, disabled }: { label: string; checked: boolean; onChange(checked: boolean): void; disabled?: boolean }) {
  return (
    <label className="check">
      <input type="checkbox" checked={checked} disabled={disabled} onChange={(e) => onChange(e.target.checked)} />
      {label}
    </label>
  );
}

/** The browser's own modal dialog: it keeps the keyboard inside and closes on Escape. */
export function Modal({ title, onClose, children }: { title: string; onClose(): void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null);
  const heading = useId();
  useEffect(() => {
    const dialog = ref.current!;
    if (!dialog.open) dialog.showModal();
    // showModal puts the keyboard on the first control, which is Close. Someone opening a form wants to type.
    dialog.querySelector<HTMLElement>('input, select, textarea')?.focus();
  }, []);
  return (
    <dialog ref={ref} aria-labelledby={heading} onCancel={(e) => { e.preventDefault(); onClose(); }}>
      <div className="stack">
        <div className="row between heading">
          <h2 id={heading} className="grow">{title}</h2>
          <button type="button" className="btn quiet small" onClick={onClose}>Close</button>
        </div>
        {children}
      </div>
    </dialog>
  );
}

/** Asks before something that cannot be taken back, with a reason where the server needs one. */
export function Confirm({ title, message, confirm, reasonLabel, busy, error, onConfirm, onClose }: {
  title: string;
  message?: string;
  confirm: string;
  reasonLabel?: string;
  busy?: boolean;
  error?: unknown;
  onConfirm(reason: string): void;
  onClose(): void;
}) {
  const [reason, setReason] = useState('');
  return (
    <Modal title={title} onClose={onClose}>
      <form className="stack" onSubmit={(e) => { e.preventDefault(); onConfirm(reason.trim()); }}>
        {message ? <p>{message}</p> : null}
        {reasonLabel ? (
          <label className="field">
            {reasonLabel}
            <textarea value={reason} onChange={(e) => setReason(e.target.value)} maxLength={500} required />
          </label>
        ) : null}
        {error ? <Notice tone="stopped">{errorMessage(error)}</Notice> : null}
        <div className="row">
          <button className="btn danger" disabled={busy || (!!reasonLabel && !reason.trim())}>{confirm}</button>
          <button type="button" className="btn quiet" onClick={onClose}>Go back</button>
        </div>
      </form>
    </Modal>
  );
}

const Toasts = createContext<(message: string, tone?: 'error') => void>(() => {});
export const useToast = () => useContext(Toasts);

export function ToastHost({ children }: { children: ReactNode }) {
  const [shown, setShown] = useState<{ id: number; message: string }[]>([]);
  const next = useRef(0);
  const toast = useCallback((message: string) => {
    const id = ++next.current;
    setShown((all) => [...all, { id, message }]);
    setTimeout(() => setShown((all) => all.filter((t) => t.id !== id)), 5000);
  }, []);
  return (
    <Toasts.Provider value={toast}>
      {children}
      <div className="toasts" aria-live="polite">{shown.map((t) => <div key={t.id} className="toast">{t.message}</div>)}</div>
    </Toasts.Provider>
  );
}

/** A change on the server. Everything the dashboard has read is then read again, so no screen is left stale. */
export function useSave<V = void, R = unknown>(work: (input: V) => Promise<R>, options: { done?: string; after?(result: R): void; toastErrors?: boolean } = {}) {
  const queries = useQueryClient();
  const toast = useToast();
  return useMutation({
    mutationFn: work,
    onSuccess: (result) => {
      if (options.done) toast(options.done);
      options.after?.(result);
    },
    onError: (error) => {
      if (options.toastErrors) toast(errorMessage(error));
    },
    onSettled: () => queries.invalidateQueries({ queryKey: ['admin'] }),
  });
}
