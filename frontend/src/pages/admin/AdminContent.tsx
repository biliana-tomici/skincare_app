import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Eye, EyeOff, Trash2 } from 'lucide-react';
import { adminApi } from '../../api/endpoints';
import type { ContentStatus } from '../../api/types';
import { useToast } from '../../components/Toast';
import { Avatar, Loading, Pagination } from '../../components/ui';
import { timeAgo } from '../../lib/format';

const statusFilters: { value: ContentStatus | ''; label: string }[] = [
  { value: '', label: 'Toate' },
  { value: 'VISIBLE', label: 'Vizibile' },
  { value: 'HIDDEN', label: 'Ascunse' },
];

export function AdminContent() {
  const toast = useToast();
  const queryClient = useQueryClient();
  const [kind, setKind] = useState<'posts' | 'comments'>('posts');
  const [status, setStatus] = useState<ContentStatus | ''>('');
  const [page, setPage] = useState(0);

  const posts = useQuery({
    queryKey: ['admin', 'posts', status, page],
    queryFn: () => adminApi.posts('', status, page),
    enabled: kind === 'posts',
  });
  const comments = useQuery({
    queryKey: ['admin', 'comments', status, page],
    queryFn: () => adminApi.comments(status, page),
    enabled: kind === 'comments',
  });

  const done = (message: string) => () => {
    queryClient.invalidateQueries({ queryKey: ['admin'] });
    queryClient.invalidateQueries({ queryKey: ['posts'] });
    toast(message);
  };
  const setPostStatus = useMutation({
    mutationFn: ({ id, s }: { id: number; s: ContentStatus }) => adminApi.setPostStatus(id, s),
    onSuccess: done('Vizibilitate actualizată'),
  });
  const deletePost = useMutation({ mutationFn: adminApi.deletePost, onSuccess: done('Postare ștearsă') });
  const setCommentStatus = useMutation({
    mutationFn: ({ id, s }: { id: number; s: ContentStatus }) => adminApi.setCommentStatus(id, s),
    onSuccess: done('Vizibilitate actualizată'),
  });
  const deleteComment = useMutation({ mutationFn: adminApi.deleteComment, onSuccess: done('Comentariu șters') });

  const current = kind === 'posts' ? posts : comments;

  return (
    <div className="stack">
      <div className="row-between wrap">
        <div className="tabs">
          <button className={`tab ${kind === 'posts' ? 'active' : ''}`} onClick={() => { setKind('posts'); setPage(0); }}>
            Postări
          </button>
          <button className={`tab ${kind === 'comments' ? 'active' : ''}`} onClick={() => { setKind('comments'); setPage(0); }}>
            Comentarii
          </button>
        </div>
        <div className="row" style={{ gap: 8 }}>
          {statusFilters.map((f) => (
            <button key={f.label} className={`chip chip-button ${status === f.value ? 'active' : ''}`} onClick={() => { setStatus(f.value); setPage(0); }}>
              {f.label}
            </button>
          ))}
        </div>
      </div>

      <div className="card">
        {current.isLoading || !current.data ? (
          <Loading />
        ) : current.data.content.length === 0 ? (
          <p className="muted small center" style={{ padding: 24 }}>Nimic de afișat.</p>
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>{kind === 'posts' ? 'Postare' : 'Comentariu'}</th>
                  <th>Autor</th>
                  <th>Stare</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {kind === 'posts'
                  ? posts.data?.content.map((p) => (
                      <tr key={p.id}>
                        <td style={{ maxWidth: 420 }}>
                          <Link to={`/app/forum/${p.id}`} style={{ fontWeight: 500 }}>
                            {p.title}
                          </Link>
                          <div className="tiny muted">
                            {timeAgo(p.createdAt)} · {p.likeCount} aprecieri · {p.commentCount} comentarii
                          </div>
                        </td>
                        <td>
                          <div className="row small">
                            <Avatar name={p.author.displayName} url={p.author.avatarUrl} size="sm" /> {p.author.displayName}
                          </div>
                        </td>
                        <td>
                          <span className={`chip ${p.status === 'VISIBLE' ? 'chip-sage' : 'chip-danger'}`}>{p.status === 'VISIBLE' ? 'Vizibilă' : 'Ascunsă'}</span>
                        </td>
                        <td>
                          <div className="row" style={{ gap: 0, justifyContent: 'flex-end' }}>
                            <button
                              className="icon-btn"
                              title={p.status === 'VISIBLE' ? 'Ascunde' : 'Fă vizibilă'}
                              onClick={() => setPostStatus.mutate({ id: p.id, s: p.status === 'VISIBLE' ? 'HIDDEN' : 'VISIBLE' })}
                            >
                              {p.status === 'VISIBLE' ? <EyeOff /> : <Eye />}
                            </button>
                            <button className="icon-btn" title="Șterge" onClick={() => confirm('Ștergi definitiv postarea?') && deletePost.mutate(p.id)}>
                              <Trash2 />
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))
                  : comments.data?.content.map((c) => (
                      <tr key={c.id}>
                        <td style={{ maxWidth: 420 }}>
                          <Link to={`/app/forum/${c.postId}`} className="small" style={{ display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>
                            {c.content}
                          </Link>
                          <div className="tiny muted">{timeAgo(c.createdAt)}</div>
                        </td>
                        <td>
                          <div className="row small">
                            <Avatar name={c.author.displayName} url={c.author.avatarUrl} size="sm" /> {c.author.displayName}
                          </div>
                        </td>
                        <td>
                          <span className={`chip ${c.status === 'VISIBLE' ? 'chip-sage' : 'chip-danger'}`}>{c.status === 'VISIBLE' ? 'Vizibil' : 'Ascuns'}</span>
                        </td>
                        <td>
                          <div className="row" style={{ gap: 0, justifyContent: 'flex-end' }}>
                            <button
                              className="icon-btn"
                              title={c.status === 'VISIBLE' ? 'Ascunde' : 'Fă vizibil'}
                              onClick={() => setCommentStatus.mutate({ id: c.id, s: c.status === 'VISIBLE' ? 'HIDDEN' : 'VISIBLE' })}
                            >
                              {c.status === 'VISIBLE' ? <EyeOff /> : <Eye />}
                            </button>
                            <button className="icon-btn" title="Șterge" onClick={() => confirm('Ștergi definitiv comentariul?') && deleteComment.mutate(c.id)}>
                              <Trash2 />
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
              </tbody>
            </table>
          </div>
        )}
        {current.data && <Pagination page={page} totalPages={current.data.totalPages} onChange={setPage} />}
      </div>
    </div>
  );
}
