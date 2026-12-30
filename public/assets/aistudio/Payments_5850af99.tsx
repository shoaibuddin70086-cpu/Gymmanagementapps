import { useEffect, useState } from 'react';
import { Plus, Receipt } from 'lucide-react';
import type { GymSettings, PaymentItem } from '../lib/api.ts';
import { formatDateIst, formatInr } from '../shared/utils.ts';
import { PaymentDialog, ReceiptDialog } from '../components/dialogs.tsx';
import { Button, Card, Empty, Loading, PageHeader, inputCls, useApi } from '../components/ui.tsx';

export default function Payments({ gym }: { gym: GymSettings }) {
  const [search, setSearch] = useState('');
  const [query, setQuery] = useState('');
  const [method, setMethod] = useState('all');
  const [adding, setAdding] = useState(false);
  const [receipt, setReceipt] = useState<PaymentItem | null>(null);

  useEffect(() => {
    const t = setTimeout(() => setQuery(search.trim()), 300);
    return () => clearTimeout(t);
  }, [search]);

  const { data, error, reload } = useApi<{ payments: PaymentItem[] }>(`/api/payments?${new URLSearchParams({ search: query, method })}`);
  const total = data?.payments.reduce((s, p) => s + p.amountInr, 0) ?? 0;

  return (
    <div className="space-y-4">
      <PageHeader title="Payments" subtitle={data ? `${data.payments.length} receipts · ${formatInr(total)}` : undefined} action={<Button onClick={() => setAdding(true)}><Plus size={16} /> Record payment</Button>} />
      <div className="grid gap-2 sm:grid-cols-[1fr_12rem]">
        <input type="search" className={inputCls} placeholder="Search receipt, reference, name or phone" value={search} onChange={(e) => setSearch(e.target.value)} />
        <select className={inputCls} value={method} onChange={(e) => setMethod(e.target.value)}>
          <option value="all">All methods</option>
          {['UPI', 'Cash', 'Card', 'Bank Transfer'].map((m) => <option key={m}>{m}</option>)}
        </select>
      </div>
      {!data ? (
        <Loading error={error} onRetry={reload} />
      ) : (
        <Card>
          {data.payments.length === 0 && <Empty>No payments found.</Empty>}
          <ul className="divide-y divide-line">
            {data.payments.map((p) => (
              <li key={p.id} className="flex items-center gap-3 py-3">
                <div className="min-w-0 flex-1">
                  <p className="truncate font-semibold">{p.memberName}</p>
                  <p className="text-xs text-ink-muted">{formatDateIst(p.paidOn)} · {p.method}</p>
                  <p className="font-mono text-xs text-ink-subtle">{p.receiptNo}</p>
                </div>
                <span className="font-mono tabular-nums text-green-300">{formatInr(p.amountInr)}</span>
                <Button variant="ghost" aria-label="View receipt" title="View receipt" onClick={() => setReceipt(p)}><Receipt size={16} /></Button>
              </li>
            ))}
          </ul>
        </Card>
      )}
      {adding && <PaymentDialog onClose={() => setAdding(false)} onSaved={reload} />}
      {receipt && <ReceiptDialog payment={receipt} gym={gym} onClose={() => setReceipt(null)} />}
    </div>
  );
}
