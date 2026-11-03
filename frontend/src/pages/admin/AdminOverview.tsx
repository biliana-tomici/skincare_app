import { useQuery } from '@tanstack/react-query';
import { EyeOff, Flag, MessageSquare, ScanFace, Users } from 'lucide-react';
import type { ReactNode } from 'react';
import { adminApi } from '../../api/endpoints';
import { Loading } from '../../components/ui';
import { CONCERNS, SKIN_TYPES, concernColor, concernLabel, skinTypeLabel } from '../../lib/labels';

const skinColors = ['#c07a6b', '#c39a5f', '#7f9a80', '#9a8fb5', '#d0a497'];

function Stat({ icon, label, value, tint }: { icon: ReactNode; label: string; value: number; tint: [string, string] }) {
  return (
    <div className="card stat">
      <span className="stat-icon" style={{ background: tint[0], color: tint[1] }}>
        {icon}
      </span>
      <span className="small muted">{label}</span>
      <span className="stat-value">{value.toLocaleString('ro-RO')}</span>
    </div>
  );
}

function Distribution({ rows }: { rows: { label: string; value: number; color: string }[] }) {
  const max = Math.max(1, ...rows.map((r) => r.value));
  const total = rows.reduce((sum, r) => sum + r.value, 0);
  if (total === 0) return <p className="muted small">Nu există încă date.</p>;
  return (
    <div className="stack">
      {rows.map((r) => (
        <div key={r.label} className="stack-sm">
          <div className="row-between small">
            <span>{r.label}</span>
            <span className="muted">
              {r.value} · {Math.round((r.value / total) * 100)}%
            </span>
          </div>
          <div className="bar" style={{ height: 10 }}>
            <span style={{ width: `${(r.value / max) * 100}%`, background: r.color }} />
          </div>
        </div>
      ))}
    </div>
  );
}

export function AdminOverview() {
  const { data } = useQuery({ queryKey: ['admin', 'stats'], queryFn: adminApi.stats });
  if (!data) return <Loading />;

  return (
    <div className="stack-lg">
      <div className="grid grid-4">
        <Stat icon={<Users />} label="Utilizatori" value={data.totalUsers} tint={['var(--rose-50)', 'var(--rose)']} />
        <Stat icon={<ScanFace />} label="Analize realizate" value={data.totalAnalyses} tint={['var(--gold-50)', 'var(--gold)']} />
        <Stat icon={<MessageSquare />} label="Postări în forum" value={data.totalPosts} tint={['var(--sage-50)', 'var(--sage)']} />
        <Stat icon={<Flag />} label="Raportări deschise" value={data.openReports} tint={['var(--danger-50)', 'var(--danger)']} />
      </div>
      <div className="grid grid-2">
        <div className="card">
          <h3 style={{ marginBottom: 20 }}>Tipuri de ten detectate</h3>
          <Distribution
            rows={SKIN_TYPES.map((s, i) => ({ label: skinTypeLabel[s], value: data.analysesBySkinType[s] ?? 0, color: skinColors[i] }))}
          />
        </div>
        <div className="card">
          <h3 style={{ marginBottom: 20 }}>Probleme identificate</h3>
          <Distribution
            rows={CONCERNS.map((c) => ({ label: concernLabel[c], value: data.analysesByCondition[c] ?? 0, color: concernColor[c] }))}
          />
        </div>
      </div>
      <div className="grid grid-3">
        <div className="card row" style={{ gap: 14 }}>
          <EyeOff size={20} color="var(--muted)" />
          <div>
            <div className="small muted">Postări ascunse</div>
            <div className="serif" style={{ fontSize: '1.4rem' }}>{data.hiddenPosts}</div>
          </div>
        </div>
        <div className="card row" style={{ gap: 14 }}>
          <MessageSquare size={20} color="var(--muted)" />
          <div>
            <div className="small muted">Comentarii</div>
            <div className="serif" style={{ fontSize: '1.4rem' }}>{data.totalComments}</div>
          </div>
        </div>
        <div className="card row" style={{ gap: 14 }}>
          <Users size={20} color="var(--muted)" />
          <div>
            <div className="small muted">Administratori</div>
            <div className="serif" style={{ fontSize: '1.4rem' }}>{data.adminUsers}</div>
          </div>
        </div>
      </div>
    </div>
  );
}
