import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, Info, MessageCircleHeart, Sparkles, Trash2 } from 'lucide-react';
import { analysisApi } from '../api/endpoints';
import { AuthImage } from '../components/AuthImage';
import { ConditionBars, ProductCard } from '../components/skin';
import { useToast } from '../components/Toast';
import { ConfidenceRing, EmptyState, Loading } from '../components/ui';
import { formatDate } from '../lib/format';
import { concernLabel, skinTypeDescription, skinTypeLabel } from '../lib/labels';

export function AnalysisDetail() {
  const id = Number(useParams().id);
  const navigate = useNavigate();
  const toast = useToast();
  const queryClient = useQueryClient();
  const { data, isLoading, error } = useQuery({ queryKey: ['analysis', id], queryFn: () => analysisApi.get(id) });

  const remove = useMutation({
    mutationFn: () => analysisApi.remove(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['analyses'] });
      toast('Analiza a fost ștearsă');
      navigate('/app/history');
    },
  });

  if (isLoading) return <Loading />;
  if (error || !data) {
    return (
      <div className="page">
        <EmptyState icon={<Info />} title="Analiza nu a fost găsită" action={<Link to="/app/history" className="btn btn-primary">Înapoi la istoric</Link>} />
      </div>
    );
  }

  return (
    <div className="page">
      <div className="row-between" style={{ marginBottom: 24 }}>
        <Link to="/app/history" className="btn btn-ghost btn-sm">
          <ArrowLeft /> Istoric
        </Link>
        <button
          className="btn btn-danger btn-sm"
          onClick={() => confirm('Ștergi definitiv această analiză și fotografia?') && remove.mutate()}
        >
          <Trash2 /> Șterge
        </button>
      </div>

      <div className="result-hero fade-up">
        <div className="result-photo">
          <AuthImage path={data.imageUrl} alt="Fotografia analizată" />
        </div>
        <div className="card stack" style={{ justifyContent: 'center' }}>
          <span className="eyebrow">Rezultat · {formatDate(data.createdAt)}</span>
          <div className="row wrap" style={{ gap: 28 }}>
            <ConfidenceRing value={data.skinTypeConfidence} label="încredere" />
            <div className="grow" style={{ minWidth: 220 }}>
              <div className="small muted">Tipul tău de ten</div>
              <h1 style={{ marginTop: 4 }}>{skinTypeLabel[data.skinType]}</h1>
              <p className="muted" style={{ marginTop: 10 }}>
                {skinTypeDescription[data.skinType]}
              </p>
            </div>
          </div>
          {data.conditions.length > 0 && (
            <div className="row wrap" style={{ gap: 8 }}>
              {data.conditions.map((c) => (
                <span key={c.condition} className="chip chip-rose">
                  {concernLabel[c.condition]}
                </span>
              ))}
            </div>
          )}
        </div>
      </div>

      <div className="grid split-wide-right" style={{ marginTop: 20 }}>
        <div className="card">
          <h3 style={{ marginBottom: 20 }}>Ce am observat</h3>
          <ConditionBars conditions={data.conditions} />
        </div>
        <div className="card">
          <h3 className="row" style={{ gap: 10, marginBottom: 20 }}>
            <Sparkles size={18} color="var(--gold)" /> Recomandări pentru tine
          </h3>
          <ol className="reco-list">
            {data.recommendations.map((r, i) => (
              <li key={i}>
                <span className="reco-num">{i + 1}</span>
                <span>{r}</span>
              </li>
            ))}
          </ol>
          <Link to="/app/chat" className="btn btn-outline btn-sm" style={{ marginTop: 18 }}>
            <MessageCircleHeart /> Am întrebări despre rutină
          </Link>
        </div>
      </div>

      {data.recommendedProducts.length > 0 && (
        <div style={{ marginTop: 40 }}>
          <h2 style={{ marginBottom: 6 }}>Produse potrivite</h2>
          <p className="muted" style={{ marginBottom: 20 }}>
            Selectate după tipul tău de ten și problemele identificate.
          </p>
          <div className="grid grid-auto">
            {data.recommendedProducts.map((p) => (
              <ProductCard key={p.id} product={p} />
            ))}
          </div>
        </div>
      )}

      <div className="alert alert-info row" style={{ marginTop: 32, gap: 10, alignItems: 'flex-start' }}>
        <Info size={18} style={{ flexShrink: 0, marginTop: 1 }} />
        <span>{data.disclaimer}</span>
      </div>
    </div>
  );
}
