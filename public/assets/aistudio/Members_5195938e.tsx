import { useEffect, useState } from 'react';
import { IndianRupee, MessageCircle, Pencil, Plus, Trash2 } from 'lucide-react';
import { apiRequest, type MemberItem } from '../lib/api.ts';
import { formatDateIst, formatPhoneDisplay, getInitials } from '../shared/utils.ts';
import { MemberDialog, PaymentDialog, StatusBadgeText, WhatsAppDialog } from '../components/dialogs.tsx';
import { Badge, Button, Card, Confirm, Empty, Loading, PageHeader, inputCls, useApi, useToast } from '../components/ui.tsx';

export default function Members({ isOwner }: { isOwner: boolean }) {
  const notify = useToast();
  const [search, setSearch] = useState('');
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('all');
  const [dialog, setDialog] = useState<{ type: 'add' | 'edit' | 'pay' | 'msg' | 'delete'; member?: MemberItem } | null>(null);

  useEffect(() => {
    const t = setTimeout(() => setQuery(search.trim()), 300);
    return () => clearTimeout(t);
  }, [search]);

  const { data, error, reload } = useApi<{ members: MemberItem[] }>(`/api/members?${new URLSearchParams({ search: query, status })}`);
  const close = () => setDialog(null);
  const target = dialog?.member;

  return (
    <div className="space-y-4">
      <PageHeader title="Members" subtitle={data ? `${data.members.length} shown` : undefined} action={<Button onClick={() => setDialog({ type: 'add' })}><Plus size={16} /> Add member</Button>} />
      <input type="search" className={inputCls} placeholder="Search name, phone, code or trainer" value={search} onChange={(e) => setSearch(e.target.value)} />
      <div className="flex gap-2 overflow-x-auto">
        {[['all', 'All'], ['active', 'Active'], ['expiring', 'Expiring'], ['expired', 'Expired']].map(([k, l]) => (
          <Button key={k} variant={status === k ? 'primary' : 'ghost'} onClick={() => setStatus(k)}>{l}</Button>
        ))}
      </div>

      {!data ? (
        <Loading error={error} onRetry={reload} />
      ) : (
        <Card>
          {data.members.length === 0 && <Empty>No members found.</Empty>}
          <ul className="divide-y divide-line">
            {data.members.map((m) => {
              const s = StatusBadgeText(m.expiryDate);
              return (
                <li key={m.id} className="flex flex-col gap-2 py-3 sm:flex-row sm:items-center">
                  <div className="flex min-w-0 flex-1 items-center gap-3">
                    <span className="grid size-10 shrink-0 place-items-center rounded-full bg-accent-soft text-sm font-bold text-green-300">{getInitials(m.fullName)}</span>
                    <div className="min-w-0 flex-1">
                      <p className="truncate font-semibold">{m.fullName}</p>
                      <p className="text-xs text-ink-muted">{m.memberCode} · {formatPhoneDisplay(m.whatsappNumber)}</p>
                      <p className="text-xs text-ink-subtle">{m.planName ?? 'No plan'} · till {formatDateIst(m.expiryDate)}</p>
                    </div>
                    <Badge tone={s.tone}>{s.label}</Badge>
                  </div>
                  <div className="flex justify-end gap-2">
                    <Button variant="ghost" aria-label="Record payment" title="Record payment" onClick={() => setDialog({ type: 'pay', member: m })}><IndianRupee size={16} /></Button>
                    <Button variant="ghost" aria-label="Send WhatsApp" title="Send WhatsApp" onClick={() => setDialog({ type: 'msg', member: m })}><MessageCircle size={16} /></Button>
                    <Button variant="ghost" aria-label="Edit" title="Edit" onClick={() => setDialog({ type: 'edit', member: m })}><Pencil size={16} /></Button>
                    {isOwner && <Button variant="danger" aria-label="Delete" title="Delete" onClick={() => setDialog({ type: 'delete', member: m })}><Trash2 size={16} /></Button>}
                  </div>
                </li>
              );
            })}
          </ul>
        </Card>
      )}

      {(dialog?.type === 'add' || dialog?.type === 'edit') && <MemberDialog member={target} onClose={close} onSaved={reload} />}
      {dialog?.type === 'pay' && <PaymentDialog member={target} onClose={close} onSaved={reload} />}
      {dialog?.type === 'msg' && target && <WhatsAppDialog member={target} onClose={close} />}
      {dialog?.type === 'delete' && target && (
        <Confirm
          message={`Delete ${target.fullName}? Their payments, attendance and message history will also be deleted.`}
          confirmLabel="Delete member"
          onClose={close}
          onConfirm={async () => {
            await apiRequest(`/api/members/${target.id}`, { method: 'DELETE' });
            notify('Member deleted.');
            reload();
          }}
        />
      )}
    </div>
  );
}
