import { useState } from 'react';
import { BarChart3, Flag, MessagesSquare, ShoppingBag, Users } from 'lucide-react';
import { AdminOverview } from './AdminOverview';
import { AdminUsers } from './AdminUsers';
import { AdminReports } from './AdminReports';
import { AdminContent } from './AdminContent';
import { AdminProducts } from './AdminProducts';

const tabs = [
  { id: 'overview', label: 'Privire generală', icon: BarChart3, component: AdminOverview },
  { id: 'reports', label: 'Raportări', icon: Flag, component: AdminReports },
  { id: 'content', label: 'Conținut', icon: MessagesSquare, component: AdminContent },
  { id: 'users', label: 'Utilizatori', icon: Users, component: AdminUsers },
  { id: 'products', label: 'Produse', icon: ShoppingBag, component: AdminProducts },
] as const;

export function AdminPage() {
  const [active, setActive] = useState<(typeof tabs)[number]['id']>('overview');
  const Current = tabs.find((t) => t.id === active)!.component;

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <span className="eyebrow">Administrare</span>
          <h1 style={{ marginTop: 10 }}>Panou de control</h1>
          <p>Moderează comunitatea, gestionează utilizatorii și catalogul de produse.</p>
        </div>
      </div>
      <div className="tabs" style={{ marginBottom: 28 }}>
        {tabs.map(({ id, label, icon: Icon }) => (
          <button key={id} className={`tab ${active === id ? 'active' : ''}`} onClick={() => setActive(id)}>
            <Icon /> {label}
          </button>
        ))}
      </div>
      <Current />
    </div>
  );
}
