import { useState } from 'react';
import { Undo2 } from 'lucide-react';
import { apiRequest, type AttendanceItem, type MemberItem } from '../lib/api.ts';
import { formatTimeIst } from '../shared/utils.ts';
import { StatusBadgeText } from '../components/dialogs.tsx';
import { Badge, Button, Card, Empty, Loading, PageHeader, inputCls, useAction, useApi, useToast } from '../components/ui.tsx';

export default function CheckIn() {
  const notify = useToast();
  const { busy, run } = useAction();
  const [term, setTerm] = useState('');
  const members = useApi<{ members: MemberItem[] }>('/api/members');
  const { data, error, reload } = useApi<{ attendance: AttendanceItem[] }>('/api/attendance');

  const t = term.trim().toLowerCase();
  const digits = t.replace(/\D/g, '');
  const matches = t.length < 2 ? [] : (members.data?.members ?? [])
    .filter((m) => m.fullName.toLowerCase().includes(t) || m.memberCode.toLowerCase().includes(t) || (digits.length >= 3 && m.whatsappNumber.includes(digits)))
    .slice(0, 6);

  const checkIn = (m: MemberItem) =>
    run(async () => {
      const res = await apiRequest<{ alreadyCheckedIn: boolean; isExpired: boolean }>('/api/attendance/check-in', {
        method: 'POST',
        body: JSON.stringify({ memberId: m.id, method: /^\d[\d\s+]*$/.test(t) ? 'phone' : 'name' }),
      });
      const base = res.alreadyCheckedIn ? `${m.fullName} is already checked in today.` : `${m.fullName} checked in.`;
      notify(res.isExpired ? `${base} Membership expired, please collect renewal.` : base, res.isExpired);
      setTerm('');
      reload();
    });

  return (
    <div className="space-y-4">
      <PageHeader title="Check-in" subtitle={data ? `${data.attendance.length} today` : undefined} />
      <input type="search" autoFocus className={`${inputCls} min-h-14 text-base`} placeholder="Type name or phone number" value={term} onChange={(e) => setTerm(e.target.value)} />
      {members.error && <p className="text-sm text-red-300">{members.error}</p>}
      {t.length >= 2 && (
        <Card>
          {matches.length === 0 && <Empty>{members.data ? 'No matching member.' : 'Loading members…'}</Empty>}
          <ul className="divide-y divide-line">
            {matches.map((m) => {
              const s = StatusBadgeText(m.expiryDate);
              return (
                <li key={m.id} className="flex items-center gap-3 py-2.5">
                  <div className="min-w-0 flex-1">
                    <p className="truncate font-semibold">{m.fullName}</p>
                    <p className="text-xs text-ink-muted">{m.memberCode}</p>
                  </div>
                  <Badge tone={s.tone}>{s.label}</Badge>
                  <Button disabled={busy} onClick={() => checkIn(m)}>Check in</Button>
                </li>
              );
            })}
          </ul>
        </Card>
      )}
      {!data ? (
        <Loading error={error} onRetry={reload} />
      ) : (
        <Card>
          <h2 className="mb-2 font-bold">Present today</h2>
          {data.attendance.length === 0 && <Empty>No check-ins yet.</Empty>}
          <ul className="divide-y divide-line">
            {data.attendance.map((a) => (
              <li key={a.id} className="flex items-center gap-3 py-2.5">
                <div className="min-w-0 flex-1">
                  <p className="truncate font-semibold">{a.fullName}</p>
                  <p className="text-xs text-ink-muted">{a.planName ?? 'No plan'} · by {a.checkedInBy}</p>
                </div>
                <span className="font-mono text-sm text-ink-muted">{formatTimeIst(a.checkInTime)}</span>
                <Button variant="ghost" aria-label="Undo check-in" title="Undo check-in" disabled={busy} onClick={() => run(async () => { await apiRequest(`/api/attendance/${a.id}`, { method: 'DELETE' }); reload(); })}>
                  <Undo2 size={16} />
                </Button>
              </li>
            ))}
          </ul>
        </Card>
      )}
    </div>
  );
}
