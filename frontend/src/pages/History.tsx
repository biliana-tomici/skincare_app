import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { History as HistoryIcon, ScanFace } from 'lucide-react';
import { analysisApi } from '../api/endpoints';
import { AuthImage } from '../components/AuthImage';
import { EmptyState, Loading, Pagination } from '../components/ui';
import { formatDate, percent } from '../lib/format';
import { concernLabel, skinTypeLabel } from '../lib/labels';

export function HistoryPage() {
  const [page, setPage] = useState(0);
  const { data, isLoading } = useQuery({ queryKey: ['analyses', page], queryFn: () => analysisApi.list(page, 12) });

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <span className="eyebrow">Evoluție</span>
          <h1 style={{ marginTop: 10 }}>Istoricul analizelor</h1>
          <p>Urmărește cum se schimbă pielea ta în timp. Fă o analiză la câteva săptămâni pentru comparație.</p>
        </div>
        <Link to="/app/analyze" className="btn btn-rose">
          <ScanFace /> Analiză nouă
        </Link>
      </div>

      {isLoading ? (
        <Loading />
      ) : !data || data.content.length === 0 ? (
        <div className="card">
          <EmptyState
            icon={<HistoryIcon />}
            title="Nicio analiză încă"
            text="După prima analiză, rezultatele tale vor apărea aici."
            action={<Link to="/app/analyze" className="btn btn-primary">Fă prima analiză</Link>}
          />
        </div>
      ) : (
        <>
          <div className="grid grid-auto">
            {data.content.map((a) => (
              <Link key={a.id} to={`/app/analyses/${a.id}`} className="card card-hover fade-up" style={{ padding: 14 }}>
                <div className="history-thumb">
                  <AuthImage path={a.imageUrl} alt="" />
                </div>
                <div style={{ padding: '14px 4px 4px' }}>
                  <div className="row-between">
                    <h4>Ten {skinTypeLabel[a.skinType].toLowerCase()}</h4>
                    <span className="tiny muted">{percent(a.skinTypeConfidence)}</span>
                  </div>
                  <div className="tiny muted" style={{ marginTop: 2 }}>
                    {formatDate(a.createdAt)}
                  </div>
                  <div className="row wrap" style={{ gap: 6, marginTop: 12 }}>
                    {a.conditions.length === 0 ? (
                      <span className="chip chip-sage">Fără probleme notabile</span>
                    ) : (
                      a.conditions.slice(0, 3).map((c) => (
                        <span key={c.condition} className="chip chip-rose">
                          {concernLabel[c.condition]}
                        </span>
                      ))
                    )}
                  </div>
                </div>
              </Link>
            ))}
          </div>
          <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </div>
  );
}
