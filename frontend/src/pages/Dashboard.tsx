import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ArrowRight, Heart, MessageCircle, MessageCircleHeart, ScanFace, Sparkles, Sun } from 'lucide-react';
import { analysisApi, forumApi } from '../api/endpoints';
import { useAuth } from '../auth/AuthContext';
import { AuthImage } from '../components/AuthImage';
import { ConditionBars } from '../components/skin';
import { Avatar, ConfidenceRing, EmptyState } from '../components/ui';
import { formatDate, greeting, timeAgo } from '../lib/format';
import { skinTypeDescription, skinTypeLabel } from '../lib/labels';

const dailyTips = [
  'Aplică protecția solară și în zilele înnorate — razele UVA trec prin nori și geamuri.',
  'Introdu un singur produs nou o dată și testează-l 2 săptămâni înainte să evaluezi rezultatul.',
  'Ordinea corectă: de la textura cea mai fluidă la cea mai densă.',
  'Retinoizii și exfolianții puternici se folosesc seara, nu în aceeași rutină.',
  'Schimbă fața de pernă de 1–2 ori pe săptămână, mai ales dacă ai tendință acneică.',
];

export function Dashboard() {
  const { user } = useAuth();
  const analyses = useQuery({ queryKey: ['analyses', 0], queryFn: () => analysisApi.list(0, 4) });
  const latestId = analyses.data?.content[0]?.id;
  const latest = useQuery({
    queryKey: ['analysis', latestId],
    queryFn: () => analysisApi.get(latestId!),
    enabled: latestId !== undefined,
  });
  const posts = useQuery({ queryKey: ['posts', '', 0], queryFn: () => forumApi.posts('', 0) });
  const tip = dailyTips[new Date().getDate() % dailyTips.length];

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <span className="eyebrow">{formatDate(new Date().toISOString())}</span>
          <h1 style={{ marginTop: 10 }}>
            {greeting()}, {user?.displayName.split(' ')[0]}
          </h1>
          <p>Iată o privire de ansamblu asupra pielii tale și a noutăților din comunitate.</p>
        </div>
        <Link to="/app/analyze" className="btn btn-rose">
          <ScanFace /> Analiză nouă
        </Link>
      </div>

      <div className="grid split-wide-left">
        <div className="card fade-up">
          {latest.data ? (
            <div className="row" style={{ gap: 28, alignItems: 'stretch', flexWrap: 'wrap' }}>
              <div className="history-thumb" style={{ width: 150, aspectRatio: '4/5' }}>
                <AuthImage path={latest.data.imageUrl} alt="Ultima analiză" />
              </div>
              <div className="grow stack" style={{ minWidth: 240 }}>
                <div className="row-between">
                  <div>
                    <div className="tiny muted">Ultima analiză · {timeAgo(latest.data.createdAt)}</div>
                    <h2 style={{ marginTop: 4 }}>Ten {skinTypeLabel[latest.data.skinType].toLowerCase()}</h2>
                  </div>
                  <ConfidenceRing value={latest.data.skinTypeConfidence} size={84} />
                </div>
                <p className="small muted">{skinTypeDescription[latest.data.skinType]}</p>
                <ConditionBars conditions={latest.data.conditions.slice(0, 3)} />
                <Link to={`/app/analyses/${latest.data.id}`} className="btn btn-outline btn-sm" style={{ alignSelf: 'flex-start' }}>
                  Vezi rezultatul complet <ArrowRight />
                </Link>
              </div>
            </div>
          ) : analyses.isLoading || latest.isLoading ? (
            <div className="skeleton" style={{ height: 220 }} />
          ) : (
            <EmptyState
              icon={<ScanFace />}
              title="Începe cu prima analiză"
              text="Încarcă o fotografie cu fața, în lumină naturală, și află în câteva secunde ce tip de ten ai."
              action={
                <Link to="/app/analyze" className="btn btn-primary">
                  Analizează-ți pielea
                </Link>
              }
            />
          )}
        </div>

        <div className="stack">
          <div className="card fade-up" style={{ background: 'linear-gradient(150deg, #fbf0ec, #f4ddd4)', border: 0 }}>
            <div className="row" style={{ gap: 10, color: 'var(--rose-600)' }}>
              <Sun size={18} /> <span className="eyebrow" style={{ color: 'inherit' }}>Sfatul zilei</span>
            </div>
            <p className="serif" style={{ fontSize: '1.2rem', marginTop: 12, lineHeight: 1.4 }}>
              {tip}
            </p>
          </div>
          <Link to="/app/chat" className="card card-hover fade-up row" style={{ gap: 16 }}>
            <span className="feature-icon" style={{ margin: 0, background: 'var(--sage-50)', color: 'var(--sage)' }}>
              <MessageCircleHeart />
            </span>
            <div className="grow">
              <h4>Întreabă asistentul</h4>
              <p className="small muted">Ingrediente, rutine, ordinea produselor.</p>
            </div>
            <ArrowRight size={18} color="var(--muted)" />
          </Link>
        </div>
      </div>

      {latest.data && latest.data.recommendations.length > 0 && (
        <div className="card fade-up" style={{ marginTop: 20 }}>
          <div className="card-title">
            <h3 className="row" style={{ gap: 10 }}>
              <Sparkles size={18} color="var(--gold)" /> Rutina ta recomandată
            </h3>
          </div>
          <ol className="reco-list">
            {latest.data.recommendations.slice(0, 3).map((r, i) => (
              <li key={i}>
                <span className="reco-num">{i + 1}</span>
                <span>{r}</span>
              </li>
            ))}
          </ol>
        </div>
      )}

      <div style={{ marginTop: 40 }}>
        <div className="row-between" style={{ marginBottom: 16 }}>
          <h2>Din comunitate</h2>
          <Link to="/app/forum" className="btn btn-ghost btn-sm">
            Vezi tot <ArrowRight />
          </Link>
        </div>
        <div className="grid grid-3">
          {posts.data?.content.slice(0, 3).map((p) => (
            <Link key={p.id} to={`/app/forum/${p.id}`} className="card card-hover post-card">
              <div className="post-meta">
                <Avatar name={p.author.displayName} url={p.author.avatarUrl} size="sm" />
                <span className="truncate">{p.author.displayName}</span>
                <span>·</span>
                <span>{timeAgo(p.createdAt)}</span>
              </div>
              <h4>{p.title}</h4>
              <p className="small muted" style={{ display: '-webkit-box', WebkitLineClamp: 3, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>
                {p.excerpt}
              </p>
              <div className="row small muted" style={{ marginTop: 'auto', gap: 14 }}>
                <span className="row" style={{ gap: 5 }}>
                  <Heart size={15} /> {p.likeCount}
                </span>
                <span className="row" style={{ gap: 5 }}>
                  <MessageCircle size={15} /> {p.commentCount}
                </span>
              </div>
            </Link>
          ))}
          {posts.data?.content.length === 0 && (
            <div className="card" style={{ gridColumn: '1 / -1' }}>
              <EmptyState icon={<MessageCircle />} title="Încă nu există discuții" text="Fii primul care împărtășește o recomandare." />
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
