import { useEffect, type ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { ChevronLeft, ChevronRight, Droplet, X } from 'lucide-react';
import { initials } from '../lib/format';

export function Brand({ to }: { to?: string }) {
  const content = (
    <>
      <span className="brand-mark">
        <Droplet strokeWidth={2.2} />
      </span>
      <span className="brand-name">Lumière</span>
    </>
  );
  return to ? (
    <Link to={to} className="brand" style={{ padding: 0 }}>
      {content}
    </Link>
  ) : (
    <div className="brand">{content}</div>
  );
}

export function Avatar({ name, url, size }: { name: string; url?: string | null; size?: 'sm' | 'lg' }) {
  return (
    <span className={`avatar ${size ? `avatar-${size}` : ''}`}>
      {url ? <img src={url} alt="" referrerPolicy="no-referrer" /> : initials(name)}
    </span>
  );
}

export function Spinner() {
  return <span className="spinner" aria-label="Se încarcă" />;
}

export function Loading() {
  return (
    <div className="loading-block">
      <Spinner />
    </div>
  );
}

export function EmptyState({
  icon,
  title,
  text,
  action,
}: {
  icon: ReactNode;
  title: string;
  text?: string;
  action?: ReactNode;
}) {
  return (
    <div className="empty">
      <div className="empty-icon">{icon}</div>
      <h3>{title}</h3>
      {text && <p style={{ maxWidth: 380 }}>{text}</p>}
      {action && <div style={{ marginTop: 10 }}>{action}</div>}
    </div>
  );
}

export function Modal({
  title,
  onClose,
  children,
  width,
}: {
  title: string;
  onClose: () => void;
  children: ReactNode;
  width?: number;
}) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return (
    <div className="modal-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className="modal" style={width ? { maxWidth: width } : undefined} role="dialog" aria-label={title}>
        <div className="row-between" style={{ marginBottom: 20 }}>
          <h3>{title}</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Închide">
            <X />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}

export function Pagination({ page, totalPages, onChange }: { page: number; totalPages: number; onChange: (p: number) => void }) {
  if (totalPages <= 1) return null;
  return (
    <div className="pagination">
      <button className="icon-btn" disabled={page === 0} onClick={() => onChange(page - 1)} aria-label="Pagina anterioară">
        <ChevronLeft />
      </button>
      <span className="small muted">
        Pagina {page + 1} din {totalPages}
      </span>
      <button
        className="icon-btn"
        disabled={page + 1 >= totalPages}
        onClick={() => onChange(page + 1)}
        aria-label="Pagina următoare"
      >
        <ChevronRight />
      </button>
    </div>
  );
}

export function ConfidenceRing({ value, size = 120, label }: { value: number; size?: number; label?: string }) {
  const stroke = 9;
  const radius = (size - stroke) / 2;
  const circumference = 2 * Math.PI * radius;
  return (
    <div className="ring" style={{ width: size, height: size }}>
      <svg width={size} height={size}>
        <defs>
          <linearGradient id="ring-gradient" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stopColor="#e5aa9b" />
            <stop offset="100%" stopColor="#a8604f" />
          </linearGradient>
        </defs>
        <circle cx={size / 2} cy={size / 2} r={radius} fill="none" stroke="var(--bg-deep)" strokeWidth={stroke} />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke="url(#ring-gradient)"
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={circumference * (1 - value)}
          style={{ transition: 'stroke-dashoffset 1s cubic-bezier(.2,.8,.2,1)' }}
        />
      </svg>
      <div className="ring-label">
        <strong>{Math.round(value * 100)}%</strong>
        {label && <div className="tiny muted">{label}</div>}
      </div>
    </div>
  );
}

/** Renders assistant text with light formatting: paragraphs, "-"/"•"/"1." lists and **bold**. */
export function RichText({ text }: { text: string }) {
  const blocks: ReactNode[] = [];
  let list: string[] = [];
  const flush = () => {
    if (list.length) {
      blocks.push(
        <ul key={blocks.length}>
          {list.map((item, i) => (
            <li key={i}>{bold(item)}</li>
          ))}
        </ul>,
      );
      list = [];
    }
  };
  for (const raw of text.split('\n')) {
    const line = raw.trim();
    const item = line.match(/^(?:[-•*]|\d+[.)])\s+(.*)$/);
    if (item) {
      list.push(item[1]);
    } else {
      flush();
      if (line) blocks.push(<p key={blocks.length}>{bold(line)}</p>);
    }
  }
  flush();
  return <>{blocks}</>;
}

function bold(text: string) {
  return text.split(/(\*\*[^*]+\*\*)/g).map((part, i) =>
    part.startsWith('**') && part.endsWith('**') ? <strong key={i}>{part.slice(2, -2)}</strong> : part,
  );
}
