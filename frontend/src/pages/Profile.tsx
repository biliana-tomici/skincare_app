import { useState, type FormEvent } from 'react';
import { ShieldCheck } from 'lucide-react';
import { ApiError } from '../api/client';
import { authApi } from '../api/endpoints';
import { useAuth } from '../auth/AuthContext';
import { useToast } from '../components/Toast';
import { Avatar, Spinner } from '../components/ui';
import { formatDate } from '../lib/format';

export function Profile() {
  const { user, setUser, logout } = useAuth();
  const toast = useToast();
  const [displayName, setDisplayName] = useState(user?.displayName ?? '');
  const [avatarUrl, setAvatarUrl] = useState(user?.avatarUrl ?? '');
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  if (!user) return null;
  const hasPassword = user.provider === 'LOCAL';

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setErrors({});
    setError(null);
    try {
      const updated = await authApi.updateProfile({
        displayName: displayName.trim(),
        avatarUrl: avatarUrl.trim() || null,
        ...(newPassword ? { newPassword, currentPassword: currentPassword || undefined } : {}),
      });
      setUser(updated);
      setCurrentPassword('');
      setNewPassword('');
      toast('Profil actualizat');
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length) setErrors(err.fieldErrors);
      else setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="page page-narrow">
      <div className="page-header">
        <div>
          <span className="eyebrow">Cont</span>
          <h1 style={{ marginTop: 10 }}>Profilul meu</h1>
        </div>
      </div>

      <div className="card row wrap" style={{ gap: 20, marginBottom: 20 }}>
        <Avatar name={user.displayName} url={user.avatarUrl} size="lg" />
        <div className="grow">
          <h3>{user.displayName}</h3>
          <div className="muted small">{user.email}</div>
          <div className="row wrap" style={{ gap: 8, marginTop: 10 }}>
            <span className="chip chip-sage">{user.provider === 'GOOGLE' ? 'Cont Google' : 'Cont email'}</span>
            {user.role === 'ADMIN' && (
              <span className="chip chip-gold">
                <ShieldCheck /> Administrator
              </span>
            )}
            <span className="chip">Membru din {formatDate(user.createdAt)}</span>
          </div>
        </div>
      </div>

      <form className="card stack" onSubmit={submit}>
        <h3>Informații personale</h3>
        {error && <div className="alert">{error}</div>}
        <div className="grid grid-2">
          <div className="field">
            <label htmlFor="name">Nume afișat</label>
            <input id="name" className="input" required maxLength={100} value={displayName} onChange={(e) => setDisplayName(e.target.value)} />
            {errors.displayName && <span className="error">{errors.displayName}</span>}
          </div>
          <div className="field">
            <label htmlFor="avatar">URL poză de profil</label>
            <input id="avatar" className="input" type="url" placeholder="https://…" value={avatarUrl} onChange={(e) => setAvatarUrl(e.target.value)} />
            {errors.avatarUrl && <span className="error">{errors.avatarUrl}</span>}
          </div>
        </div>

        <hr className="divider" style={{ margin: '8px 0' }} />
        <div>
          <h3>{hasPassword ? 'Schimbă parola' : 'Setează o parolă'}</h3>
          <p className="small muted" style={{ marginTop: 4 }}>
            {hasPassword
              ? 'Lasă câmpurile goale dacă nu vrei să schimbi parola.'
              : 'Opțional — îți permite să te autentifici și cu email și parolă, nu doar cu Google.'}
          </p>
        </div>
        <div className="grid grid-2">
          {hasPassword && (
            <div className="field">
              <label htmlFor="current">Parola actuală</label>
              <input id="current" className="input" type="password" autoComplete="current-password" value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} />
            </div>
          )}
          <div className="field">
            <label htmlFor="new">Parolă nouă</label>
            <input id="new" className="input" type="password" minLength={8} autoComplete="new-password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
            {errors.newPassword && <span className="error">{errors.newPassword}</span>}
          </div>
        </div>

        <div className="row-between wrap" style={{ marginTop: 8 }}>
          <button type="button" className="btn btn-ghost" onClick={logout}>
            Deconectare
          </button>
          <button className="btn btn-primary" disabled={busy}>
            {busy ? <Spinner /> : 'Salvează modificările'}
          </button>
        </div>
      </form>
    </div>
  );
}
