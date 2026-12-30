import { IndianRupee, ScanLine, Users, AlarmClock } from 'lucide-react';
import { useState } from 'react';
import type { DashboardData, MemberItem } from '../lib/api.ts';
import { formatInr, formatTimeIst, formatDateIst } from '../shared/utils.ts';
import { PaymentDialog, StatusBadgeText, WhatsAppDialog } from '../components/dialogs.tsx';
import { Badge, Button, Card, Empty, Loading, PageHeader, useApi } from '../components/ui.tsx';

export default function Dashboard() {
  const { data, error, reload } = useApi<DashboardData>('/api/dashboard');
  const [pay, setPay] = useState<MemberItem | null>(null);
  const [msg, setMsg] = useState<MemberItem | null>(null);
  if (!data) return <Loading error={error} onRetry={reload} />;

  const m = data.metrics;
  const max = Math.max(1, ...data.revenueSeries.map((r) => r.total));
  const stats = [
    { label: 'This month', value: formatInr(m.thisMonthCollection), note: 'collected', Icon: IndianRupee },
    { label: 'Active members', value: m.activeMembers, note: `of ${m.totalMembers} total`, Icon: Users },
    { label: 'Pending renewals', value: m.pendingRenewalsCount, note: `${formatInr(m.pendingRenewalsAmount)} to collect`, Icon: AlarmClock },
    { label: 'Check-ins today', value: m.todayAttendance, note: `${m.expiredMembers} memberships expired`, Icon: ScanLine },
  ];

  return (
    <div className="space-y-4">
      <PageHeader title="Dashboard" subtitle={formatDateIst(data.todayIst)} />
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {stats.map(({ label, value, note, Icon }) => (
          <Card key={label}>
            <div className="flex items-center justify-between text-xs font-semibold text-ink-muted">
              {label} <Icon size={16} className="text-accent" />
            </div>
            <p className="mt-2 font-display text-2xl font-bold tabular-nums">{value}</p>
            <p className="text-xs text-ink-subtle">{note}</p>
          </Card>
        ))}
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <h2 className="mb-4 font-bold">Revenue, last 6 months</h2>
          <div className="flex h-44 items-stretch gap-3">
            {data.revenueSeries.map((r) => (
              <div key={r.key} className="flex flex-1 flex-col items-center gap-1" title={`${r.month}: ${formatInr(r.total)} (UPI ${formatInr(r.upi)}, Cash ${formatInr(r.cash)}, Other ${formatInr(r.other)})`}>
                <div className="flex w-full flex-1 flex-col justify-end gap-0.5">
                  <div className="rounded-t bg-ink-subtle" style={{ height: `${(r.other / max) * 100}%` }} />
                  <div className="bg-green-200" style={{ height: `${(r.cash / max) * 100}%` }} />
                  <div className="bg-accent" style={{ height: `${(r.upi / max) * 100}%` }} />
                </div>
                <span className="text-[11px] text-ink-muted">{r.month}</span>
              </div>
            ))}
          </div>
          <div className="mt-3 flex flex-wrap gap-x-4 gap-y-1 text-xs text-ink-muted">
            <span><i className="mr-1.5 inline-block size-2 rounded-full bg-accent" />UPI</span>
            <span><i className="mr-1.5 inline-block size-2 rounded-full bg-green-200" />Cash</span>
            <span><i className="mr-1.5 inline-block size-2 rounded-full bg-ink-subtle" />Card / Bank</span>
          </div>
        </Card>

        <Card>
          <h2 className="mb-2 font-bold">Expiring in 7 days</h2>
          {data.expiringSoon.length === 0 && <Empty>No renewals due this week.</Empty>}
          <ul className="divide-y divide-line">
            {data.expiringSoon.map((x) => {
              const s = StatusBadgeText(x.expiryDate);
              return (
                <li key={x.id} className="flex flex-wrap items-center gap-2 py-2.5">
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-semibold">{x.fullName}</p>
                    <p className="text-xs text-ink-muted">{x.planName}</p>
                  </div>
                  <Badge tone={s.tone}>{s.label}</Badge>
                  <Button variant="ghost" onClick={() => setMsg(x)}>Remind</Button>
                  <Button onClick={() => setPay(x)}>Renew</Button>
                </li>
              );
            })}
          </ul>
        </Card>
      </div>

      <Card>
        <h2 className="mb-2 font-bold">Today's check-ins</h2>
        {data.recentCheckIns.length === 0 && <Empty>No one has checked in yet today.</Empty>}
        <ul className="divide-y divide-line">
          {data.recentCheckIns.map((c) => (
            <li key={c.id} className="flex justify-between py-2 text-sm">
              <span>{c.fullName}</span>
              <span className="font-mono text-ink-muted">{formatTimeIst(c.checkInTime)}</span>
            </li>
          ))}
        </ul>
      </Card>

      {pay && <PaymentDialog member={pay} onClose={() => setPay(null)} onSaved={reload} />}
      {msg && <WhatsAppDialog member={msg} onClose={() => setMsg(null)} />}
    </div>
  );
}
