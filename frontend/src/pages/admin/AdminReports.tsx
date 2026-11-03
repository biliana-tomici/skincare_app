import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, EyeOff, Flag, X } from 'lucide-react';
import { adminApi } from '../../api/endpoints';
import type { ReportStatus } from '../../api/types';
import { useToast } from '../../components/Toast';
import { EmptyState, Loading, Pagination } from '../../components/ui';
import { timeAgo } from '../../lib/format';

const filters: { value: ReportStatus | ''; label: string }[] = [
  { value: 'OPEN', label: 'Deschise' },
  { value: 'RESOLVED', label: 'Rezolvate' },
  { value: 'DISMISSED', label: 'Respinse' },
  { value: '', label: 'Toate' },
];

const statusChip: Record<ReportStatus, [string, string]> = {
  OPEN: ['chip-rose', 'Deschisă'],
  RESOLVED: ['chip-sage', 'Rezolvată'],
  DISMISSED: ['', 'Respinsă'],
};

export function AdminReports() {
  const toast = useToast();
  const queryClient = useQueryClient();
  const [status, setStatus] = useState<ReportStatus | ''>('OPEN');
  const [page, setPage] = useState(0);
  const { data, isLoading } = useQuery({ queryKey: ['admin', 'reports', status, page], queryFn: () => adminApi.reports(status, page) });

  const resolve = useMutation({
    mutationFn: ({ id, status, hide }: { id: number; status: ReportStatus; hide: boolean }) => adminApi.resolveReport(id, status, hide),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin'] });
      queryClient.invalidateQueries({ queryKey: ['posts'] });
      toast('Raportare procesată');
    },
    onError: (err: Error) => toast(err.message, 'error'),
  });

  return (
    <div className="stack">
      <div className="row wrap" style={{ gap: 8 }}>
        {filters.map((f) => (
          <button
            key={f.label}
            className={`chip chip-button ${status === f.value ? 'active' : ''}`}
            onClick={() => {
              setStatus(f.value);
              setPage(0);
            }}
          >
            {f.label}
          </button>
        ))}
      </div>

      {isLoading || !data ? (
        <Loading />
      ) : data.content.length === 0 ? (
        <div className="card">
          <EmptyState icon={<Flag />} title="Nicio raportare" text="Comunitatea e liniștită. Revino mai târziu." />
        </div>
      ) : (
        <>
          {data.content.map((r) => {
            const [chipClass, chipLabel] = statusChip[r.status];
            return (
              <div key={r.id} className="card stack-sm fade-up">
                <div className="row-between wrap">
                  <div className="row wrap" style={{ gap: 8 }}>
                    <span className="chip">{r.targetType === 'POST' ? 'Postare' : 'Comentariu'}</span>
                    <span className={`chip ${chipClass}`}>{chipLabel}</span>
                    {r.targetStatus === 'HIDDEN' && (
                      <span className="chip chip-danger">
                        <EyeOff /> Ascuns
                      </span>
                    )}
                  </div>
                  <span className="tiny muted">
                    raportat de {r.reporter.displayName} · {timeAgo(r.createdAt)}
                  </span>
                </div>
                <div style={{ padding: '12px 16px', background: 'var(--surface-soft)', border: '1px solid var(--line)', borderRadius: 12 }}>
                  {r.targetPreview ? (
                    <>
                      <div className="tiny muted">de {r.targetAuthor?.displayName}</div>
                      <div style={{ marginTop: 2 }}>{r.targetPreview}</div>
                    </>
                  ) : (
                    <span className="muted small">Conținutul nu mai există.</span>
                  )}
                </div>
                <p className="small">
                  <strong style={{ fontWeight: 500 }}>Motiv:</strong> {r.reason}
                </p>
                <div className="row-between wrap" style={{ marginTop: 6 }}>
                  {r.postId ? (
                    <Link to={`/app/forum/${r.postId}`} className="btn btn-ghost btn-sm">
                      Deschide discuția
                    </Link>
                  ) : (
                    <span />
                  )}
                  {r.status === 'OPEN' ? (
                    <div className="row wrap" style={{ gap: 8 }}>
                      <button className="btn btn-outline btn-sm" onClick={() => resolve.mutate({ id: r.id, status: 'DISMISSED', hide: false })}>
                        <X /> Respinge
                      </button>
                      <button className="btn btn-outline btn-sm" onClick={() => resolve.mutate({ id: r.id, status: 'RESOLVED', hide: false })}>
                        <Check /> Rezolvă
                      </button>
                      {r.targetPreview && (
                        <button className="btn btn-rose btn-sm" onClick={() => resolve.mutate({ id: r.id, status: 'RESOLVED', hide: true })}>
                          <EyeOff /> Ascunde conținutul
                        </button>
                      )}
                    </div>
                  ) : (
                    r.resolvedBy && <span className="tiny muted">procesat de {r.resolvedBy.displayName}</span>
                  )}
                </div>
              </div>
            );
          })}
          <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </div>
  );
}
