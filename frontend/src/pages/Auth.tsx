import { useState, type FormEvent, type ReactNode } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Lock, Mail, User as UserIcon } from 'lucide-react';
import { ApiError } from '../api/client';
import { googleLoginUrl } from '../api/endpoints';
import { useAuth } from '../auth/AuthContext';
import { Brand, Spinner } from '../components/ui';

function GoogleIcon() {
  return (
    <svg width="18" height="18" viewBox="0 0 48 48" aria-hidden>
      <path fill="#FFC107" d="M43.6 20.1H42V20H24v8h11.3C33.7 32.7 29.2 36 24 36c-6.6 0-12-5.4-12-12s5.4-12 12-12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 12.9 4 4 12.9 4 24s8.9 20 20 20 20-8.9 20-20c0-1.3-.1-2.6-.4-3.9z" />
      <path fill="#FF3D00" d="M6.3 14.7l6.6 4.8C14.7 15.1 19 12 24 12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 16.3 4 9.7 8.3 6.3 14.7z" />
      <path fill="#4CAF50" d="M24 44c5.2 0 9.9-2 13.4-5.2l-6.2-5.2C29.2 35.1 26.7 36 24 36c-5.2 0-9.6-3.3-11.3-8l-6.5 5C9.5 39.6 16.2 44 24 44z" />
      <path fill="#1976D2" d="M43.6 20.1H42V20H24v8h11.3c-.8 2.2-2.2 4.2-4.1 5.6l6.2 5.2C37 39.2 44 34 44 24c0-1.3-.1-2.6-.4-3.9z" />
    </svg>
  );
}

function AuthShell({ title, subtitle, children }: { title: string; subtitle: ReactNode; children: ReactNode }) {
  return (
    <div className="auth">
      <div className="auth-art">
        <Brand to="/" />
        <div className="blob" style={{ width: 360, height: 360, background: '#fff', opacity: 0.35, top: '30%', left: '30%', zIndex: 0 }} />
        <blockquote style={{ position: 'relative' }}>
          „Cea mai bună rutină de îngrijire este cea pe care o înțelegi.”
        </blockquote>
        <p className="small" style={{ position: 'relative', opacity: 0.75 }}>
          Analiză AI · Recomandări personalizate · Comunitate
        </p>
      </div>
      <div className="auth-form">
        <div className="stack-lg fade-up">
          <div>
            <h1 style={{ fontSize: '2rem' }}>{title}</h1>
            <p className="muted" style={{ marginTop: 8 }}>
              {subtitle}
            </p>
          </div>
          {children}
        </div>
      </div>
    </div>
  );
}

function GoogleButton() {
  return (
    <>
      <a href={googleLoginUrl} className="btn btn-lg btn-block google-btn">
        <GoogleIcon /> Continuă cu Google
      </a>
      <div className="or">sau cu email</div>
    </>
  );
}

export function Login() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  if (user) return <Navigate to="/app" replace />;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(email, password);
      navigate((location.state as { from?: string } | null)?.from ?? '/app', { replace: true });
    } catch (err) {
      setError(err instanceof ApiError && err.status === 401 ? 'Email sau parolă incorectă.' : (err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      title="Bine ai revenit"
      subtitle={
        <>
          Nu ai cont? <Link to="/register" style={{ color: 'var(--rose-600)', fontWeight: 500 }}>Înregistrează-te</Link>
        </>
      }
    >
      <div className="stack">
        <GoogleButton />
        <form className="stack" onSubmit={submit}>
          {error && <div className="alert">{error}</div>}
          <div className="field">
            <label htmlFor="email">Email</label>
            <div className="input-icon">
              <Mail />
              <input id="email" className="input" type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />
            </div>
          </div>
          <div className="field">
            <label htmlFor="password">Parolă</label>
            <div className="input-icon">
              <Lock />
              <input id="password" className="input" type="password" required autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />
            </div>
          </div>
          <button className="btn btn-primary btn-lg btn-block" disabled={busy}>
            {busy ? <Spinner /> : 'Autentificare'}
          </button>
        </form>
      </div>
    </AuthShell>
  );
}

export function Register() {
  const { user, register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ displayName: '', email: '', password: '' });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  if (user) return <Navigate to="/app" replace />;

  const set = (key: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setErrors({});
    try {
      await register(form.email, form.password, form.displayName);
      navigate('/app/analyze', { replace: true });
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length) setErrors(err.fieldErrors);
      else setError(err instanceof ApiError && err.status === 409 ? 'Există deja un cont cu acest email.' : (err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      title="Creează-ți contul"
      subtitle={
        <>
          Ai deja cont? <Link to="/login" style={{ color: 'var(--rose-600)', fontWeight: 500 }}>Autentifică-te</Link>
        </>
      }
    >
      <div className="stack">
        <GoogleButton />
        <form className="stack" onSubmit={submit}>
          {error && <div className="alert">{error}</div>}
          <div className="field">
            <label htmlFor="name">Nume</label>
            <div className="input-icon">
              <UserIcon />
              <input id="name" className="input" required maxLength={100} value={form.displayName} onChange={set('displayName')} />
            </div>
            {errors.displayName && <span className="error">{errors.displayName}</span>}
          </div>
          <div className="field">
            <label htmlFor="email">Email</label>
            <div className="input-icon">
              <Mail />
              <input id="email" className="input" type="email" required autoComplete="email" value={form.email} onChange={set('email')} />
            </div>
            {errors.email && <span className="error">{errors.email}</span>}
          </div>
          <div className="field">
            <label htmlFor="password">Parolă</label>
            <div className="input-icon">
              <Lock />
              <input id="password" className="input" type="password" required minLength={8} autoComplete="new-password" value={form.password} onChange={set('password')} />
            </div>
            <span className="tiny muted">Minimum 8 caractere.</span>
            {errors.password && <span className="error">{errors.password}</span>}
          </div>
          <button className="btn btn-primary btn-lg btn-block" disabled={busy}>
            {busy ? <Spinner /> : 'Creează cont'}
          </button>
        </form>
      </div>
    </AuthShell>
  );
}
