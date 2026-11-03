import { useState, type FormEvent } from 'react';
import { ApiError } from '../api/client';
import { forumApi } from '../api/endpoints';
import type { ReportTarget } from '../api/types';
import { Modal, Spinner } from './ui';
import { useToast } from './Toast';

export function PostEditor({
  initial,
  onClose,
  onSubmit,
}: {
  initial?: { title: string; content: string };
  onClose: () => void;
  onSubmit: (title: string, content: string) => Promise<unknown>;
}) {
  const [title, setTitle] = useState(initial?.title ?? '');
  const [content, setContent] = useState(initial?.content ?? '');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await onSubmit(title.trim(), content.trim());
      onClose();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title={initial ? 'Editează postarea' : 'Postare nouă'} onClose={onClose} width={640}>
      <form className="stack" onSubmit={submit}>
        {error && <div className="alert">{error}</div>}
        <div className="field">
          <label htmlFor="post-title">Titlu</label>
          <input
            id="post-title"
            className="input"
            required
            maxLength={200}
            placeholder="ex. Rutina mea pentru ten mixt care chiar funcționează"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
        </div>
        <div className="field">
          <label htmlFor="post-content">Conținut</label>
          <textarea
            id="post-content"
            className="textarea"
            style={{ minHeight: 200 }}
            required
            maxLength={10000}
            placeholder="Împărtășește produsele, pașii și rezultatele tale…"
            value={content}
            onChange={(e) => setContent(e.target.value)}
          />
        </div>
        <div className="row" style={{ justifyContent: 'flex-end' }}>
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Renunță
          </button>
          <button className="btn btn-primary" disabled={busy || !title.trim() || !content.trim()}>
            {busy ? <Spinner /> : initial ? 'Salvează' : 'Publică'}
          </button>
        </div>
      </form>
    </Modal>
  );
}

const reasons = ['Spam sau reclamă', 'Limbaj ofensator', 'Informații medicale periculoase', 'Altceva'];

export function ReportDialog({
  targetType,
  targetId,
  onClose,
}: {
  targetType: ReportTarget;
  targetId: number;
  onClose: () => void;
}) {
  const toast = useToast();
  const [reason, setReason] = useState(reasons[0]);
  const [details, setDetails] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    try {
      await forumApi.report(targetType, targetId, details.trim() ? `${reason}: ${details.trim()}` : reason);
      toast('Mulțumim! Un moderator va verifica raportarea.');
      onClose();
    } catch (err) {
      toast(err instanceof ApiError && err.status === 409 ? 'Ai raportat deja acest conținut.' : (err as Error).message, 'error');
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title={targetType === 'POST' ? 'Raportează postarea' : 'Raportează comentariul'} onClose={onClose}>
      <form className="stack" onSubmit={submit}>
        <div className="row wrap" style={{ gap: 8 }}>
          {reasons.map((r) => (
            <button type="button" key={r} className={`chip chip-button ${r === reason ? 'active' : ''}`} onClick={() => setReason(r)}>
              {r}
            </button>
          ))}
        </div>
        <div className="field">
          <label htmlFor="report-details">Detalii (opțional)</label>
          <textarea id="report-details" className="textarea" maxLength={800} value={details} onChange={(e) => setDetails(e.target.value)} />
        </div>
        <div className="row" style={{ justifyContent: 'flex-end' }}>
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Renunță
          </button>
          <button className="btn btn-rose" disabled={busy}>
            {busy ? <Spinner /> : 'Trimite raportarea'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
