import { useState, type FormEvent } from 'react';
import { Plus } from 'lucide-react';
import { apiRequest, type PlanItem } from '../lib/api.ts';
import { formatInr } from '../shared/utils.ts';
import { Badge, Button, Card, Confirm, Empty, Field, Loading, Modal, PageHeader, Toggle, inputCls, useAction, useApi, useToast } from '../components/ui.tsx';

function PlanDialog({ plan, onClose, onSaved }: { plan?: PlanItem; onClose: () => void; onSaved: () => void }) {
  const notify = useToast();
  const { busy, run } = useAction();
  const [name, setName] = useState(plan?.name ?? '');
  const [durationDays, setDays] = useState(String(plan?.durationDays ?? 30));
  const [feeInr, setFee] = useState(String(plan?.feeInr ?? ''));
  const [description, setDescription] = useState(plan?.description ?? '');
  const [isActive, setActive] = useState(plan?.isActive ?? true);

  const submit = (e: FormEvent) => {
    e.preventDefault();
    run(async () => {
      await apiRequest(plan ? `/api/plans/${plan.id}` : '/api/plans', {
        method: plan ? 'PATCH' : 'POST',
        body: JSON.stringify({ name, durationDays: Number(durationDays), feeInr: Number(feeInr), description, isActive }),
      });
      notify('Plan saved.');
      onSaved();
      onClose();
    });
  };

  return (
    <Modal title={plan ? 'Edit plan' : 'New plan'} onClose={onClose}>
      <form onSubmit={submit} className="space-y-3">
        <Field label="Plan name"><input className={inputCls} required minLength={2} value={name} onChange={(e) => setName(e.target.value)} /></Field>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Duration (days)"><input type="number" min={1} max={1825} required className={inputCls} value={durationDays} onChange={(e) => setDays(e.target.value)} /></Field>
          <Field label="Fee (₹)"><input type="number" min={0} required className={inputCls} value={feeInr} onChange={(e) => setFee(e.target.value)} /></Field>
        </div>
        <Field label="Description"><textarea className={inputCls} rows={2} maxLength={300} value={description} onChange={(e) => setDescription(e.target.value)} /></Field>
        <Toggle label="Available for new members" checked={isActive} onChange={setActive} />
        <Button type="submit" disabled={busy} className="w-full">Save plan</Button>
      </form>
    </Modal>
  );
}

export default function Plans({ isOwner }: { isOwner: boolean }) {
  const { data, error, reload } = useApi<{ plans: PlanItem[] }>('/api/plans');
  const [editing, setEditing] = useState<PlanItem | 'new' | null>(null);
  const [deleting, setDeleting] = useState<PlanItem | null>(null);

  return (
    <div className="space-y-4">
      <PageHeader title="Plans" subtitle={isOwner ? undefined : 'Only the owner can change plans.'} action={isOwner && <Button onClick={() => setEditing('new')}><Plus size={16} /> New plan</Button>} />
      {!data ? (
        <Loading error={error} onRetry={reload} />
      ) : (
        <>
          {data.plans.length === 0 && <Card><Empty>No plans yet. {isOwner && 'Add your first plan to get started.'}</Empty></Card>}
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {data.plans.map((p) => (
              <Card key={p.id}>
                <div className="flex items-start justify-between gap-2">
                  <h2 className="font-bold">{p.name}</h2>
                  <Badge tone={p.isActive ? 'green' : 'grey'}>{p.isActive ? 'Active' : 'Hidden'}</Badge>
                </div>
                <p className="mt-3 font-mono text-3xl">{formatInr(p.feeInr)}</p>
                <p className="text-sm text-ink-muted">{p.durationDays} days · {p.memberCount ?? 0} members</p>
                {p.description && <p className="mt-2 text-sm text-ink-subtle">{p.description}</p>}
                {isOwner && (
                  <div className="mt-4 flex gap-2">
                    <Button variant="ghost" onClick={() => setEditing(p)}>Edit</Button>
                    <Button variant="danger" onClick={() => setDeleting(p)}>Delete</Button>
                  </div>
                )}
              </Card>
            ))}
          </div>
        </>
      )}
      {editing && <PlanDialog plan={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} onSaved={reload} />}
      {deleting && (
        <Confirm
          message={`Delete "${deleting.name}"? Members on this plan will show as "No plan".`}
          confirmLabel="Delete plan"
          onClose={() => setDeleting(null)}
          onConfirm={async () => { await apiRequest(`/api/plans/${deleting.id}`, { method: 'DELETE' }); reload(); }}
        />
      )}
    </div>
  );
}
