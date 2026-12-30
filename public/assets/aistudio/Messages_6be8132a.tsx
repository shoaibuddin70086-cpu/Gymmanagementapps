import { useState, type FormEvent } from 'react';
import { apiRequest, type MessageLogItem, type MessageTemplateItem } from '../lib/api.ts';
import { formatDateTimeIst, formatPhoneDisplay } from '../shared/utils.ts';
import { Badge, Button, Card, Empty, Field, Loading, Modal, PageHeader, Toggle, inputCls, useAction, useApi, useToast } from '../components/ui.tsx';

interface Overview {
  configured: boolean;
  templates: MessageTemplateItem[];
  logs: MessageLogItem[];
}

function TemplateDialog({ template, onClose, onSaved }: { template: MessageTemplateItem; onClose: () => void; onSaved: () => void }) {
  const notify = useToast();
  const { busy, run } = useAction();
  const [f, setF] = useState(template);
  const submit = (e: FormEvent) => {
    e.preventDefault();
    run(async () => {
      const { templateName, title, languageCode, category, body, metaApproved, enabled } = f;
      await apiRequest(`/api/messages/templates/${template.id}`, {
        method: 'PATCH',
        body: JSON.stringify({ templateName, title, languageCode, category, body, metaApproved, enabled }),
      });
      notify('Template saved.');
      onSaved();
      onClose();
    });
  };
  return (
    <Modal title={template.title} onClose={onClose}>
      <form onSubmit={submit} className="space-y-3">
        <Field label="Meta template name"><input className={inputCls} required value={f.templateName} onChange={(e) => setF({ ...f, templateName: e.target.value })} /></Field>
        <Field label="Language code" hint="Must match the template's language in Meta, for example en, en_US or en_GB.">
          <input className={inputCls} required minLength={2} value={f.languageCode} onChange={(e) => setF({ ...f, languageCode: e.target.value })} />
        </Field>
        <Field label="Message" hint="Keep {{placeholders}} in the same order as your Meta-approved template.">
          <textarea className={inputCls} rows={6} required minLength={10} maxLength={1024} value={f.body} onChange={(e) => setF({ ...f, body: e.target.value })} />
        </Field>
        <Toggle label="Enabled" checked={f.enabled} onChange={(v) => setF({ ...f, enabled: v })} />
        <Toggle label="Approved by Meta" checked={f.metaApproved} onChange={(v) => setF({ ...f, metaApproved: v })} />
        <Button type="submit" disabled={busy} className="w-full">Save template</Button>
      </form>
    </Modal>
  );
}

const statusTone = { sent: 'green', logged: 'grey', failed: 'red', skipped_no_consent: 'amber' } as const;

export default function Messages({ isOwner }: { isOwner: boolean }) {
  const notify = useToast();
  const { busy, run } = useAction();
  const { data, error, reload } = useApi<Overview>('/api/messages/overview');
  const [editing, setEditing] = useState<MessageTemplateItem | null>(null);
  if (!data) return <Loading error={error} onRetry={reload} />;

  const runJob = () =>
    run(async () => {
      const { summary } = await apiRequest<{ summary: { matched: number; sent: number; logged: number; failed: number } }>('/api/whatsapp/run-daily-job', { method: 'POST' });
      notify(`Matched ${summary.matched}: sent ${summary.sent}, logged ${summary.logged}, failed ${summary.failed}.`);
      reload();
    });

  return (
    <div className="space-y-4">
      <PageHeader title="WhatsApp" action={isOwner && <Button disabled={busy} onClick={runJob}>Run today's reminders</Button>} />
      {!data.configured && (
        <p className="rounded-xl bg-amber-400/12 px-4 py-3 text-sm text-amber-200">
          Test mode: messages are only logged, not sent. Set WHATSAPP_API_TOKEN and WHATSAPP_PHONE_NUMBER_ID on the server to send them.
        </p>
      )}
      <div className="grid gap-3 sm:grid-cols-2">
        {data.templates.map((t) => (
          <Card key={t.id}>
            <div className="flex items-start justify-between gap-2">
              <h2 className="font-bold">{t.title}</h2>
              <Badge tone={t.enabled ? 'green' : 'grey'}>{t.enabled ? 'On' : 'Off'}</Badge>
            </div>
            <p className="mt-2 text-sm text-ink-muted">{t.body}</p>
            {isOwner && <Button variant="ghost" className="mt-3" onClick={() => setEditing(t)}>Edit</Button>}
          </Card>
        ))}
      </div>
      <Card>
        <h2 className="mb-2 font-bold">Recent messages</h2>
        {data.logs.length === 0 && <Empty>No messages yet.</Empty>}
        <ul className="divide-y divide-line">
          {data.logs.map((l) => (
            <li key={l.id} className="py-3">
              <div className="flex items-center justify-between gap-2">
                <p className="text-sm font-semibold">{l.memberName}</p>
                <Badge tone={statusTone[l.status as keyof typeof statusTone] ?? 'grey'}>{l.status.replaceAll('_', ' ')}</Badge>
              </div>
              <p className="text-xs text-ink-subtle">{formatPhoneDisplay(l.phone)} · {formatDateTimeIst(l.createdAt)}</p>
              <p className="mt-1 text-sm text-ink-muted">{l.messageBody}</p>
              {l.errorMessage && <p className="mt-1 text-xs text-red-300">{l.errorMessage}</p>}
            </li>
          ))}
        </ul>
      </Card>
      {editing && <TemplateDialog template={editing} onClose={() => setEditing(null)} onSaved={reload} />}
    </div>
  );
}
