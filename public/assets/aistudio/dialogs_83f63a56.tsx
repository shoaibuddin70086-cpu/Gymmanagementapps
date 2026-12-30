import { useState, type FormEvent } from 'react';
import { MessageCircle, Printer } from 'lucide-react';
import { apiRequest, type GymSettings, type MemberItem, type PaymentItem, type PlanItem } from '../lib/api.ts';
import { addDaysYmd, formatDateIst, formatInr, formatPhoneDisplay, getMemberStatus, getTodayIst } from '../shared/utils.ts';
import { Button, Field, Modal, Toggle, inputCls, useAction, useApi, useToast } from './ui.tsx';

export function StatusBadgeText(expiryDate: string) {
  const s = getMemberStatus(expiryDate);
  return { label: s.label, tone: s.status === 'active' ? 'green' : s.status === 'expiring' ? 'amber' : 'red' } as const;
}

export function MemberDialog({ member, onClose, onSaved }: { member?: MemberItem; onClose: () => void; onSaved: () => void }) {
  const notify = useToast();
  const { busy, run } = useAction();
  const plans = useApi<{ plans: PlanItem[] }>('/api/plans').data?.plans ?? [];
  const [f, setF] = useState({
    fullName: member?.fullName ?? '',
    whatsappNumber: member?.whatsappNumber ?? '',
    planId: member?.planId ? String(member.planId) : '',
    joinDate: member?.joinDate ?? getTodayIst(),
    expiryDate: member?.expiryDate ?? '',
    trainer: member?.trainer ?? '',
    notes: member?.notes ?? '',
    whatsappConsent: member?.whatsappConsent ?? true,
    sendWelcome: true,
  });
  const set = <K extends keyof typeof f>(k: K, v: (typeof f)[K]) => setF((p) => ({ ...p, [k]: v }));
  const plan = plans.find((p) => String(p.id) === f.planId);

  const submit = (e: FormEvent) => {
    e.preventDefault();
    run(async () => {
      const { sendWelcome, expiryDate, planId, ...rest } = f;
      const body = {
        ...rest,
        planId: planId ? Number(planId) : null,
        ...(expiryDate ? { expiryDate } : {}),
        ...(member ? {} : { sendWelcome }),
      };
      await apiRequest(member ? `/api/members/${member.id}` : '/api/members', {
        method: member ? 'PATCH' : 'POST',
        body: JSON.stringify(body),
      });
      notify(member ? 'Member updated.' : 'Member added.');
      onSaved();
      onClose();
    });
  };

  return (
    <Modal title={member ? 'Edit member' : 'Add member'} onClose={onClose}>
      <form onSubmit={submit} className="space-y-3">
        <Field label="Full name">
          <input className={inputCls} required minLength={2} value={f.fullName} onChange={(e) => set('fullName', e.target.value)} />
        </Field>
        <Field label="WhatsApp number">
          <input className={inputCls} required minLength={10} inputMode="tel" placeholder="98765 43210" value={f.whatsappNumber} onChange={(e) => set('whatsappNumber', e.target.value)} />
        </Field>
        <Field label="Plan">
          <select className={inputCls} value={f.planId} onChange={(e) => set('planId', e.target.value)}>
            <option value="">No plan</option>
            {plans.filter((p) => p.isActive || p.id === member?.planId).map((p) => (
              <option key={p.id} value={p.id}>{p.name} · {formatInr(p.feeInr)} · {p.durationDays} days</option>
            ))}
          </select>
        </Field>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Join date">
            <input type="date" className={inputCls} required value={f.joinDate} onChange={(e) => set('joinDate', e.target.value)} />
          </Field>
          <Field label="Expiry date" hint={f.expiryDate ? undefined : `Auto: ${formatDateIst(addDaysYmd(f.joinDate || getTodayIst(), plan?.durationDays ?? 30))}`}>
            <input type="date" className={inputCls} value={f.expiryDate} onChange={(e) => set('expiryDate', e.target.value)} />
          </Field>
        </div>
        <Field label="Trainer">
          <input className={inputCls} value={f.trainer} onChange={(e) => set('trainer', e.target.value)} />
        </Field>
        <Field label="Notes">
          <textarea className={inputCls} rows={2} maxLength={500} value={f.notes} onChange={(e) => set('notes', e.target.value)} />
        </Field>
        <Toggle label="Member agreed to WhatsApp messages" checked={f.whatsappConsent} onChange={(v) => set('whatsappConsent', v)} />
        {!member && <Toggle label="Send welcome message" checked={f.sendWelcome} onChange={(v) => set('sendWelcome', v)} />}
        <Button type="submit" disabled={busy} className="w-full">{busy ? 'Saving…' : 'Save member'}</Button>
      </form>
    </Modal>
  );
}

export function PaymentDialog({ member, onClose, onSaved }: { member?: MemberItem; onClose: () => void; onSaved: () => void }) {
  const notify = useToast();
  const { busy, run } = useAction();
  const plans = useApi<{ plans: PlanItem[] }>('/api/plans').data?.plans ?? [];
  const members = useApi<{ members: MemberItem[] }>('/api/members').data?.members ?? [];
  const [memberId, setMemberId] = useState(member ? String(member.id) : '');
  const [planId, setPlanId] = useState<string | null>(null);
  const [amount, setAmount] = useState<string | null>(null);
  const [method, setMethod] = useState<PaymentItem['method']>('UPI');
  const [referenceNo, setReferenceNo] = useState('');
  const [paidOn, setPaidOn] = useState(getTodayIst());
  const [sendReceipt, setSendReceipt] = useState(true);

  const selected = members.find((m) => String(m.id) === memberId) ?? member;
  const effectivePlanId = planId ?? (selected?.planId ? String(selected.planId) : '');
  const plan = plans.find((p) => String(p.id) === effectivePlanId);
  const effectiveAmount = amount ?? (plan ? String(plan.feeInr) : '');
  const base = selected && selected.expiryDate >= paidOn ? selected.expiryDate : paidOn;

  const submit = (e: FormEvent) => {
    e.preventDefault();
    run(async () => {
      await apiRequest('/api/payments', {
        method: 'POST',
        body: JSON.stringify({
          memberId: Number(memberId),
          planId: plan?.id ?? null,
          amountInr: Number(effectiveAmount),
          method,
          referenceNo,
          paidOn,
          sendReceipt,
        }),
      });
      notify('Payment recorded and membership extended.');
      onSaved();
      onClose();
    });
  };

  return (
    <Modal title="Record payment" onClose={onClose}>
      <form onSubmit={submit} className="space-y-3">
        <Field label="Member">
          <select className={inputCls} required value={memberId} onChange={(e) => { setMemberId(e.target.value); setPlanId(null); setAmount(null); }}>
            <option value="">Select member</option>
            {members.map((m) => (
              <option key={m.id} value={m.id}>{m.fullName} · {m.memberCode}</option>
            ))}
          </select>
        </Field>
        <Field label="Plan">
          <select className={inputCls} value={effectivePlanId} onChange={(e) => { setPlanId(e.target.value); setAmount(null); }}>
            <option value="">No plan (extends 30 days)</option>
            {plans.map((p) => (
              <option key={p.id} value={p.id}>{p.name} · {p.durationDays} days</option>
            ))}
          </select>
        </Field>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Amount (₹)">
            <input type="number" min={1} required className={inputCls} value={effectiveAmount} onChange={(e) => setAmount(e.target.value)} />
          </Field>
          <Field label="Paid on">
            <input type="date" required className={inputCls} value={paidOn} onChange={(e) => setPaidOn(e.target.value)} />
          </Field>
          <Field label="Method">
            <select className={inputCls} value={method} onChange={(e) => setMethod(e.target.value as PaymentItem['method'])}>
              {['UPI', 'Cash', 'Card', 'Bank Transfer'].map((m) => <option key={m}>{m}</option>)}
            </select>
          </Field>
          <Field label="Reference / UTR">
            <input className={inputCls} value={referenceNo} onChange={(e) => setReferenceNo(e.target.value)} />
          </Field>
        </div>
        <Toggle label="Send WhatsApp receipt" checked={sendReceipt} onChange={setSendReceipt} />
        {selected && (
          <p className="rounded-xl bg-accent-soft px-3 py-2 text-sm text-green-200">
            New expiry: <strong>{formatDateIst(addDaysYmd(base, plan?.durationDays ?? 30))}</strong>
          </p>
        )}
        <Button type="submit" disabled={busy} className="w-full">{busy ? 'Saving…' : 'Save payment'}</Button>
      </form>
    </Modal>
  );
}

const events = [
  ['expiry_7d', 'Expiring in 7 days'],
  ['expiry_1d', 'Expires tomorrow'],
  ['expiry_0d', 'Expires today'],
  ['expiry_plus_3d', 'Expired, come back'],
  ['welcome', 'Welcome'],
];

export function WhatsAppDialog({ member, onClose }: { member: MemberItem; onClose: () => void }) {
  const notify = useToast();
  const { busy, run } = useAction();
  const days = getMemberStatus(member.expiryDate).daysLeft;
  const [eventKey, setEventKey] = useState(days < 0 ? 'expiry_plus_3d' : days === 0 ? 'expiry_0d' : days === 1 ? 'expiry_1d' : days <= 7 ? 'expiry_7d' : 'welcome');

  const openWaMe = () => {
    // Open the tab during the click, otherwise the browser blocks it after the await.
    const tab = window.open('', '_blank');
    run(async () => {
      try {
        const payload = JSON.stringify({ memberId: member.id, eventKey });
        const preview = await apiRequest<{ messageBody: string; waMeUrl: string }>('/api/messages/preview', { method: 'POST', body: payload });
        await apiRequest('/api/messages/log-wame', { method: 'POST', body: JSON.stringify({ memberId: member.id, eventKey, messageBody: preview.messageBody }) });
        if (tab) { tab.opener = null; tab.location.href = preview.waMeUrl; }
        onClose();
      } catch (err) {
        tab?.close();
        throw err;
      }
    });
  };

  const sendViaApi = () =>
    run(async () => {
      const { result } = await apiRequest<{ result: { status: string; error?: string } }>('/api/messages/send-manual', {
        method: 'POST',
        body: JSON.stringify({ memberId: member.id, eventKey }),
      });
      if (result.status === 'failed') throw new Error(result.error || 'WhatsApp send failed.');
      notify(result.status === 'sent' ? 'Message sent.' : result.status === 'logged' ? 'Test mode: message logged, not sent.' : 'Not sent: no WhatsApp consent.');
      onClose();
    });

  return (
    <Modal title={`Message ${member.fullName}`} onClose={onClose}>
      <div className="space-y-3">
        <p className="text-sm text-ink-muted">{formatPhoneDisplay(member.whatsappNumber)}</p>
        <Field label="Template">
          <select className={inputCls} value={eventKey} onChange={(e) => setEventKey(e.target.value)}>
            {events.map(([k, l]) => <option key={k} value={k}>{l}</option>)}
          </select>
        </Field>
        {!member.whatsappConsent && <p className="text-sm text-amber-300">This member has not agreed to WhatsApp messages.</p>}
        <Button className="w-full" disabled={busy || !member.whatsappConsent} onClick={openWaMe}><MessageCircle size={16} /> Open in WhatsApp</Button>
        <Button variant="ghost" className="w-full" disabled={busy || !member.whatsappConsent} onClick={sendViaApi}>Send automatically (Cloud API)</Button>
      </div>
    </Modal>
  );
}

export function ReceiptDialog({ payment, gym, onClose }: { payment: PaymentItem; gym: GymSettings; onClose: () => void }) {
  const rows: Array<[string, string]> = [
    ['Receipt no.', payment.receiptNo],
    ['Date', formatDateIst(payment.paidOn)],
    ['Member', `${payment.memberName} (${payment.memberCode})`],
    ['Phone', formatPhoneDisplay(payment.memberPhone)],
    ['Plan', payment.planName ?? '—'],
    ['Method', payment.method],
    ['Reference', payment.referenceNo || '—'],
    ['Valid till', formatDateIst(payment.newExpiry)],
    ['Received by', payment.recordedByName || '—'],
  ];

  // Hide the app behind the dialog so only the receipt prints.
  const print = () => {
    const root = document.getElementById('root');
    root?.classList.add('no-print');
    window.print();
    root?.classList.remove('no-print');
  };

  return (
    <Modal title="Receipt" onClose={onClose}>
      <div className="print-receipt-sheet rounded-xl border border-line bg-canvas p-5">
        <h3 className="text-xl font-bold">{gym.gymName}</h3>
        <p className="text-xs opacity-70">{[gym.address || gym.city, gym.phone].filter(Boolean).join(' · ')}</p>
        <dl className="mt-4 divide-y divide-line text-sm">
          {rows.map(([k, v]) => (
            <div key={k} className="flex justify-between gap-4 py-1.5">
              <dt className="opacity-60">{k}</dt>
              <dd className="text-right font-medium">{v}</dd>
            </div>
          ))}
        </dl>
        <div className="mt-3 flex items-baseline justify-between border-t border-line-strong pt-3">
          <span className="font-semibold">Amount paid</span>
          <span className="font-mono text-2xl">{formatInr(payment.amountInr)}</span>
        </div>
      </div>
      <Button className="no-print mt-4 w-full" onClick={print}><Printer size={16} /> Print / Save PDF</Button>
    </Modal>
  );
}
