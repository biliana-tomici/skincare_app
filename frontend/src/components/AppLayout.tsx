import { useEffect, useState, type ReactNode } from 'react';
import { Navigate, NavLink, Outlet, useLocation } from 'react-router-dom';
import {
  History,
  Home,
  LogOut,
  Menu,
  MessageCircleHeart,
  ScanFace,
  Settings,
  ShieldCheck,
  ShoppingBag,
  UsersRound,
} from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import { Avatar, Brand, Loading } from './ui';

const mainNav = [
  { to: '/app', label: 'Acasă', icon: Home, end: true },
  { to: '/app/analyze', label: 'Analiză nouă', icon: ScanFace },
  { to: '/app/history', label: 'Istoric', icon: History },
  { to: '/app/chat', label: 'Asistent AI', icon: MessageCircleHeart },
];

const communityNav = [
  { to: '/app/forum', label: 'Comunitate', icon: UsersRound },
  { to: '/app/products', label: 'Produse', icon: ShoppingBag },
];

export function AppLayout() {
  const { user, loading, logout } = useAuth();
  const location = useLocation();
  const [open, setOpen] = useState(false);

  useEffect(() => setOpen(false), [location.pathname]);

  if (loading) return <Loading />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;

  return (
    <div className="shell">
      <aside className={`sidebar ${open ? 'open' : ''}`}>
        <Brand />
        <nav className="nav">
          {mainNav.map(({ to, label, icon: Icon, end }) => (
            <NavLink key={to} to={to} end={end}>
              <Icon /> {label}
            </NavLink>
          ))}
          <div className="nav-label">Comunitate</div>
          {communityNav.map(({ to, label, icon: Icon }) => (
            <NavLink key={to} to={to}>
              <Icon /> {label}
            </NavLink>
          ))}
          {user.role === 'ADMIN' && (
            <>
              <div className="nav-label">Administrare</div>
              <NavLink to="/app/admin">
                <ShieldCheck /> Panou admin
              </NavLink>
            </>
          )}
        </nav>
        <div className="sidebar-footer stack-sm">
          <NavLink to="/app/profile" className="user-card">
            <Avatar name={user.displayName} url={user.avatarUrl} />
            <div className="grow">
              <div className="truncate" style={{ fontWeight: 500, fontSize: '.9rem' }}>
                {user.displayName}
              </div>
              <div className="truncate tiny muted">{user.email}</div>
            </div>
            <Settings size={16} color="var(--muted)" />
          </NavLink>
          <button className="btn btn-ghost btn-sm" style={{ justifyContent: 'flex-start' }} onClick={logout}>
            <LogOut /> Deconectare
          </button>
        </div>
      </aside>

      <div className="main">
        <div className="mobile-bar">
          <Brand />
          <button className="icon-btn" onClick={() => setOpen((v) => !v)} aria-label="Meniu">
            <Menu />
          </button>
        </div>
        <Outlet />
      </div>
    </div>
  );
}

export function AdminOnly({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  if (user?.role !== 'ADMIN') return <Navigate to="/app" replace />;
  return <>{children}</>;
}
