import { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Ban, Search, ShieldCheck, ShieldOff, Trash2, UserCheck } from 'lucide-react';
import { adminApi } from '../../api/endpoints';
import { useAuth } from '../../auth/AuthContext';
import { useToast } from '../../components/Toast';
import { Avatar, Loading, Pagination } from '../../components/ui';
import { formatDate } from '../../lib/format';

export function AdminUsers() {
  const { user: me } = useAuth();
  const toast = useToast();
  const queryClient = useQueryClient();
  const [search, setSearch] = useState('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);

  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery(search.trim());
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [search]);

  const { data, isLoading } = useQuery({ queryKey: ['admin', 'users', query, page], queryFn: () => adminApi.users(query, page) });
  const onDone = (message: string) => () => {
    queryClient.invalidateQueries({ queryKey: ['admin'] });
    toast(message);
  };
  const onError = (err: Error) => toast(err.message, 'error');

  const update = useMutation({
    mutationFn: ({ id, body }: { id: number; body: Parameters<typeof adminApi.updateUser>[1] }) => adminApi.updateUser(id, body),
    onSuccess: onDone('Utilizator actualizat'),
    onError,
  });
  const remove = useMutation({ mutationFn: adminApi.deleteUser, onSuccess: onDone('Utilizator șters'), onError });

  return (
    <div className="card">
      <div className="input-icon" style={{ marginBottom: 20, maxWidth: 360 }}>
        <Search />
        <input className="input" placeholder="Caută după nume sau email…" value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>
      {isLoading || !data ? (
        <Loading />
      ) : (
        <>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Utilizator</th>
                  <th>Cont</th>
                  <th>Rol</th>
                  <th>Stare</th>
                  <th>Înregistrat</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {data.content.map((u) => {
                  const self = u.id === me?.id;
                  return (
                    <tr key={u.id}>
                      <td>
                        <div className="row">
                          <Avatar name={u.displayName} url={u.avatarUrl} size="sm" />
                          <div style={{ minWidth: 0 }}>
                            <div style={{ fontWeight: 500 }}>
                              {u.displayName} {self && <span className="muted tiny">(tu)</span>}
                            </div>
                            <div className="tiny muted">{u.email}</div>
                          </div>
                        </div>
                      </td>
                      <td className="small">{u.provider === 'GOOGLE' ? 'Google' : 'Email'}</td>
                      <td>
                        <span className={`chip ${u.role === 'ADMIN' ? 'chip-gold' : ''}`}>{u.role === 'ADMIN' ? 'Admin' : 'Utilizator'}</span>
                      </td>
                      <td>
                        <span className={`chip ${u.enabled ? 'chip-sage' : 'chip-danger'}`}>{u.enabled ? 'Activ' : 'Blocat'}</span>
                      </td>
                      <td className="small muted">{formatDate(u.createdAt)}</td>
                      <td>
                        {!self && (
                          <div className="row" style={{ gap: 0, justifyContent: 'flex-end' }}>
                            <button
                              className="icon-btn"
                              title={u.role === 'ADMIN' ? 'Retrage drepturile de admin' : 'Fă administrator'}
                              onClick={() => update.mutate({ id: u.id, body: { role: u.role === 'ADMIN' ? 'USER' : 'ADMIN' } })}
                            >
                              {u.role === 'ADMIN' ? <ShieldOff /> : <ShieldCheck />}
                            </button>
                            <button
                              className="icon-btn"
                              title={u.enabled ? 'Blochează' : 'Deblochează'}
                              onClick={() => update.mutate({ id: u.id, body: { enabled: !u.enabled } })}
                            >
                              {u.enabled ? <Ban /> : <UserCheck />}
                            </button>
                            <button
                              className="icon-btn"
                              title="Șterge contul"
                              onClick={() => confirm(`Ștergi definitiv contul ${u.email} și tot conținutul lui?`) && remove.mutate(u.id)}
                            >
                              <Trash2 />
                            </button>
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </div>
  );
}
