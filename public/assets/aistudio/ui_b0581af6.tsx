import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { createPortal } from 'react-dom';
import { X } from 'lucide-react';
import { apiRequest } from '../lib/api.ts';

export const inputCls =
  'w-full min-h-11 rounded-xl border border-line-strong bg-canvas px-3 py-2 text-sm text-ink outline-none placeholder:text-ink-subtle focus:border-accent';

const variants = {
  primary: 'bg-accent text-canvas hover:bg-accent-hover',
  ghost: 'border border-line-strong text-ink hover:bg-surface-elevated',
  danger: 'border border-red-400/30 text-red-300 hover:bg-red-400/10',
};

export function Button({
  variant = 'primary',
  className = '',
  ...props
}: React.ButtonHTMLAttributes<HTMLButtonElement> & { variant?: keyof typeof variants }) {
  return (
    <button
      type="button"
      {...props}
      className={`inline-flex min-h-10 cursor-pointer items-center justify-center gap-2 rounded-xl px-4 text-sm font-semibold transition disabled:cursor-not-allowed disabled:opacity-50 ${variants[variant]} ${className}`}
    />
  );
}

export function Field({ label, hint, children }: { label: string; hint?: string; children: ReactNode }) {
  return (
    <label className="block space-y-1.5">
      <span className="text-xs font-semibold text-ink-muted">{label}</span>
      {children}
      {hint && <span className="block text-xs text-ink-subtle">{hint}</span>}
    </label>
  );
}

export function Toggle({ label, checked, onChange }: { label: string; checked: boolean; onChange: (v: boolean) => void }) {
  return (
    <label className="flex min-h-10 cursor-pointer items-center justify-between gap-3 text-sm">
      <span>{label}</span>
      <input type="checkbox" className="size-5 accent-accent" checked={checked} onChange={(e) => onChange(e.target.checked)} />
    </label>
  );
}

export function Card({ className = '', children }: { className?: string; children: ReactNode }) {
  return <section className={`rounded-2xl border border-line bg-surface p-4 sm:p-5 ${className}`}>{children}</section>;
}

const tones = {
  green: 'bg-accent-soft text-green-300',
  amber: 'bg-amber-400/12 text-amber-300',
  red: 'bg-red-400/12 text-red-300',
  grey: 'bg-surface-elevated text-ink-muted',
};

export function Badge({ tone, children }: { tone: keyof typeof tones; children: ReactNode }) {
  return <span className={`inline-block whitespace-nowrap rounded-full px-2.5 py-0.5 text-xs font-semibold ${tones[tone]}`}>{children}</span>;
}

export function PageHeader({ title, subtitle, action }: { title: string; subtitle?: string; action?: ReactNode }) {
  return (
    <header className="flex flex-wrap items-end justify-between gap-3">
      <div>
        <h1 className="text-2xl font-bold">{title}</h1>
        {subtitle && <p className="text-sm text-ink-muted">{subtitle}</p>}
      </div>
      {action}
    </header>
  );
}

export function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return createPortal(
    <div className="fixed inset-0 z-40 flex items-end justify-center bg-black/70 sm:items-center sm:p-4 print:static print:block print:bg-white">
      <div role="dialog" aria-modal="true" aria-label={title} className="max-h-[92dvh] w-full max-w-lg overflow-y-auto rounded-t-2xl border border-line-strong bg-surface p-5 sm:rounded-2xl print:max-h-none print:max-w-full print:border-0 print:bg-white">
        <div className="no-print mb-4 flex items-center justify-between gap-3">
          <h2 className="text-lg font-bold">{title}</h2>
          <button type="button" onClick={onClose} aria-label="Close" className="cursor-pointer rounded-lg p-2 text-ink-muted hover:bg-surface-elevated">
            <X size={18} />
          </button>
        </div>
        {children}
      </div>
    </div>,
    document.body,
  );
}

export function Confirm({ message, confirmLabel, onConfirm, onClose }: { message: string; confirmLabel: string; onConfirm: () => Promise<void>; onClose: () => void }) {
  const { run, busy } = useAction();
  return (
    <Modal title="Please confirm" onClose={onClose}>
      <p className="text-sm text-ink-muted">{message}</p>
      <div className="mt-5 flex justify-end gap-2">
        <Button variant="ghost" onClick={onClose}>Cancel</Button>
        <Button variant="danger" disabled={busy} onClick={() => run(async () => { await onConfirm(); onClose(); })}>{confirmLabel}</Button>
      </div>
    </Modal>
  );
}

type Notify = (message: string, isError?: boolean) => void;
const ToastContext = createContext<Notify>(() => {});
export const useToast = () => useContext(ToastContext);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toast, setToast] = useState<{ message: string; isError: boolean; id: number } | null>(null);
  const notify = useCallback<Notify>((message, isError = false) => setToast({ message, isError, id: Date.now() }), []);

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 4000);
    return () => clearTimeout(t);
  }, [toast]);

  return (
    <ToastContext.Provider value={notify}>
      {children}
      {toast &&
        createPortal(
          <div role="status" className={`no-print fixed inset-x-4 top-4 z-50 mx-auto max-w-sm rounded-xl border px-4 py-3 text-sm font-medium shadow-xl ${toast.isError ? 'border-red-400/40 bg-[#2a1515] text-red-200' : 'border-accent/40 bg-surface-elevated text-ink'}`}>
            {toast.message}
          </div>,
          document.body,
        )}
    </ToastContext.Provider>
  );
}

/** Runs a write action with a busy flag and shows any error as a toast. */
export function useAction() {
  const [busy, setBusy] = useState(false);
  const notify = useToast();
  const run = async (fn: () => Promise<void>) => {
    setBusy(true);
    try {
      await fn();
    } catch (err) {
      notify(err instanceof Error ? err.message : 'Something went wrong.', true);
    } finally {
      setBusy(false);
    }
  };
  return { busy, run };
}

export function useApi<T>(path: string) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState('');
  const [version, setVersion] = useState(0);

  useEffect(() => {
    let cancelled = false;
    apiRequest<T>(path)
      .then((d) => { if (!cancelled) { setData(d); setError(''); } })
      .catch((e: Error) => { if (!cancelled) setError(e.message); });
    return () => { cancelled = true; };
  }, [path, version]);

  const reload = useCallback(() => setVersion((v) => v + 1), []);
  return { data, error, reload };
}

export function Loading({ error, onRetry }: { error: string; onRetry: () => void }) {
  if (!error) return <p className="py-10 text-center text-sm text-ink-muted">Loading…</p>;
  return (
    <Card className="text-center">
      <p className="mb-3 text-sm text-red-300">{error}</p>
      <Button variant="ghost" onClick={onRetry}>Try again</Button>
    </Card>
  );
}

export function Empty({ children }: { children: ReactNode }) {
  return <p className="py-8 text-center text-sm text-ink-muted">{children}</p>;
}
