import { useState, type FormEvent } from 'react';
import { apiRequest, type AppUser, type GymSettings } from '../lib/api.ts';
import { Badge, Button, Card, Confirm, Field, Loading, PageHeader, Toggle, inputCls, useAction, useApi, useToast } from '../components/ui.tsx';

interface SettingsData {
  settings: GymSettings;
  team: Array<AppUser & { active: boolean }>;
  invites: Array<{ id: number; email: string; role: string }>;
}

/** Shrinks an uploaded logo so it fits comfortably in the database. */
async function toLogoDataUrl(file: File): Promise<string> {
  const bitmap = await createImageBitmap(file);
  const scale = Math.min(1, 256 / Math.max(bitmap.width, bitmap.height));
  const canvas = document.createElement('canvas');
  canvas.width = Math.round(bitmap.width * scale);
  canvas.height = Math.round(bitmap.height * scale);
  canvas.getContext('2d')!.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  return canvas.toDataURL('image/png');
}

function GymForm({ initial, onSaved }: { initial: GymSettings; onSaved: () => void }) {
  const notify = useToast();
  const { busy, run } = useAction();
  const [f, setF] = useState(initial);
  const set = <K extends keyof GymSettings>(k: K, v: GymSettings[K]) => setF((p) => ({ ...p, [k]: v }));

  const submit = (e: FormEvent) => {
    e.preventDefault();
    run(async () => {
      await apiRequest('/api/settings', { method: 'PATCH', body: JSON.stringify(f) });
      notify('Settings saved.');
      onSaved();
    });
  };

  return (
    <form onSubmit={submit} className="space-y-4">
      <Card className="space-y-3">
        <h2 className="font-bold">Gym details</h2>
        <div className="flex items-center gap-3">
          <img src={f.logoUrl} alt="Gym logo" className="size-14 rounded-xl object-cover" />
          <input type="file" accept="image/*" aria-label="Upload logo" className="min-w-0 text-sm text-ink-muted" onChange={(e) => { const file = e.target.files?.[0]; if (file) run(async () => set('logoUrl', await toLogoDataUrl(file))); }} />
        </div>
        <div className="grid gap-3 sm:grid-cols-2">
          <Field label="Gym name"><input className={inputCls} required value={f.gymName} onChange={(e) => set('gymName', e.target.value)} /></Field>
          <Field label="City"><input className={inputCls} required value={f.city} onChange={(e) => set('city', e.target.value)} /></Field>
          <Field label="Address"><input className={inputCls} value={f.address} onChange={(e) => set('address', e.target.value)} /></Field>
          <Field label="Phone"><input className={inputCls} value={f.phone} onChange={(e) => set('phone', e.target.value)} /></Field>
        </div>
      </Card>
      <Card className="space-y-3">
        <h2 className="font-bold">Automatic reminders</h2>
        <div className="grid gap-3 sm:grid-cols-3">
          <Field label="Send at (hour, IST)"><input type="number" min={6} max={21} className={inputCls} value={f.reminderHourIst} onChange={(e) => set('reminderHourIst', Number(e.target.value))} /></Field>
          <Field label="Days before expiry" hint="7 and 1 are supported"><input className={inputCls} value={f.reminderDaysBefore} onChange={(e) => set('reminderDaysBefore', e.target.value)} /></Field>
          <Field label="Days after expiry" hint="0 turns it off"><input type="number" min={0} max={30} className={inputCls} value={f.reminderDaysAfter} onChange={(e) => set('reminderDaysAfter', Number(e.target.value))} /></Field>
        </div>
        <Toggle label="Remind on expiry day" checked={f.remindOnExpiryDay} onChange={(v) => set('remindOnExpiryDay', v)} />
        <Toggle label="Welcome new members" checked={f.autoWelcomeEnabled} onChange={(v) => set('autoWelcomeEnabled', v)} />
        <Toggle label="Send payment receipts" checked={f.autoReceiptEnabled} onChange={(v) => set('autoReceiptEnabled', v)} />
      </Card>
      <Button type="submit" disabled={busy}>Save settings</Button>
    </form>
  );
}

export default function Settings({ user, onSaved }: { user: AppUser; onSaved: () => void }) {
  const notify = useToast();
  const { busy, run } = useAction();
  const { data, error, reload } = useApi<SettingsData>('/api/settings');
  const [email, setEmail] = useState('');
  const [role, setRole] = useState('staff');
  const [clearing, setClearing] = useState(false);
  if (!data) return <Loading error={error} onRetry={reload} />;

  const update = (id: number, patch: object) =>
    run(async () => {
      await apiRequest(`/api/settings/team/${id}`, { method: 'PATCH', body: JSON.stringify(patch) });
      reload();
    });

  const invite = (e: FormEvent) => {
    e.preventDefault();
    run(async () => {
      await apiRequest('/api/settings/team/invite', { method: 'POST', body: JSON.stringify({ email, role }) });
      notify('Added. They can now sign in with this Google account.');
      setEmail('');
      reload();
    });
  };

  return (
    <div className="space-y-4">
      <PageHeader title="Settings" />
      <GymForm initial={data.settings} onSaved={() => { reload(); onSaved(); }} />
      <Card className="space-y-3">
        <h2 className="font-bold">Team</h2>
        <ul className="divide-y divide-line">
          {data.team.map((u) => (
            <li key={u.id} className="flex flex-wrap items-center gap-2 py-2.5">
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-semibold">{u.fullName}</p>
                <p className="truncate text-xs text-ink-muted">{u.email}</p>
              </div>
              <Badge tone={u.active ? 'green' : 'red'}>{u.active ? u.role : 'deactivated'}</Badge>
              {u.id !== user.id && (
                <>
                  <Button variant="ghost" disabled={busy} onClick={() => update(u.id, { role: u.role === 'owner' ? 'staff' : 'owner' })}>Make {u.role === 'owner' ? 'staff' : 'owner'}</Button>
                  <Button variant={u.active ? 'danger' : 'ghost'} disabled={busy} onClick={() => update(u.id, { active: !u.active })}>{u.active ? 'Deactivate' : 'Activate'}</Button>
                </>
              )}
            </li>
          ))}
          {data.invites.map((i) => (
            <li key={`i${i.id}`} className="flex items-center gap-2 py-2.5">
              <p className="min-w-0 flex-1 truncate text-sm">{i.email}</p>
              <Badge tone="amber">invited · {i.role}</Badge>
              <Button variant="danger" disabled={busy} onClick={() => run(async () => { await apiRequest(`/api/settings/team/invite/${i.id}`, { method: 'DELETE' }); reload(); })}>Remove</Button>
            </li>
          ))}
        </ul>
        <form onSubmit={invite} className="grid gap-2 sm:grid-cols-[1fr_8rem_auto]">
          <input type="email" required className={inputCls} placeholder="staff@gmail.com" value={email} onChange={(e) => setEmail(e.target.value)} />
          <select className={inputCls} value={role} onChange={(e) => setRole(e.target.value)}>
            <option value="staff">Staff</option>
            <option value="owner">Owner</option>
          </select>
          <Button type="submit" disabled={busy}>Invite</Button>
        </form>
      </Card>
      <Card className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-sm text-ink-muted">Remove all records marked as demo data.</p>
        <Button variant="danger" onClick={() => setClearing(true)}>Clear demo data</Button>
      </Card>
      {clearing && (
        <Confirm message="Delete all demo members, plans, payments, attendance and messages?" confirmLabel="Clear demo data" onClose={() => setClearing(false)}
          onConfirm={async () => { await apiRequest('/api/settings/clear-demo', { method: 'POST' }); notify('Demo data cleared.'); }} />
      )}
    </div>
  );
}
