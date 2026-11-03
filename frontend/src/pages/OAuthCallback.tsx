import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { Brand, Spinner } from '../components/ui';

/** Landing point after Google login: the backend redirects here with `#token=...` or `?error=...`. */
export function OAuthCallback() {
  const { loginWithToken } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);
  const handled = useRef(false);

  useEffect(() => {
    if (handled.current) return;
    handled.current = true;
    const token = new URLSearchParams(window.location.hash.slice(1)).get('token');
    const queryError = new URLSearchParams(window.location.search).get('error');
    window.history.replaceState(null, '', window.location.pathname);

    if (!token) {
      setError(queryError ?? 'Autentificarea cu Google a eșuat.');
      return;
    }
    loginWithToken(token)
      .then(() => navigate('/app', { replace: true }))
      .catch(() => setError('Nu am putut finaliza autentificarea.'));
  }, [loginWithToken, navigate]);

  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center' }}>
      <div className="card stack center" style={{ alignItems: 'center', minWidth: 320 }}>
        <Brand />
        {error ? (
          <>
            <div className="alert">{error}</div>
            <Link to="/login" className="btn btn-primary">
              Înapoi la autentificare
            </Link>
          </>
        ) : (
          <>
            <Spinner />
            <p className="muted">Te conectăm…</p>
          </>
        )}
      </div>
    </div>
  );
}
