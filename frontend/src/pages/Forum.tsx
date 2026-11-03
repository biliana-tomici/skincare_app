import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { EyeOff, Heart, MessageCircle, PenLine, Search, UsersRound } from 'lucide-react';
import { forumApi } from '../api/endpoints';
import type { Page, PostSummary } from '../api/types';
import { PostEditor } from '../components/forum';
import { useToast } from '../components/Toast';
import { Avatar, EmptyState, Loading, Pagination } from '../components/ui';
import { timeAgo } from '../lib/format';

export function Forum() {
  const navigate = useNavigate();
  const toast = useToast();
  const queryClient = useQueryClient();
  const [search, setSearch] = useState('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState(false);

  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery(search.trim());
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [search]);

  const { data, isLoading } = useQuery({ queryKey: ['posts', query, page], queryFn: () => forumApi.posts(query, page) });

  const like = useMutation({
    mutationFn: forumApi.like,
    onSuccess: (res, id) => {
      queryClient.setQueryData<Page<PostSummary>>(['posts', query, page], (old) =>
        old && {
          ...old,
          content: old.content.map((p) => (p.id === id ? { ...p, likedByMe: res.liked, likeCount: res.likeCount } : p)),
        },
      );
      queryClient.invalidateQueries({ queryKey: ['post', id] });
    },
  });

  return (
    <div className="page page-narrow">
      <div className="page-header">
        <div>
          <span className="eyebrow">Comunitate</span>
          <h1 style={{ marginTop: 10 }}>Rutine și recomandări</h1>
          <p>Descoperă ce funcționează pentru alții și împărtășește propria experiență.</p>
        </div>
        <button className="btn btn-rose" onClick={() => setEditing(true)}>
          <PenLine /> Postare nouă
        </button>
      </div>

      <div className="input-icon" style={{ marginBottom: 24 }}>
        <Search />
        <input className="input" placeholder="Caută în discuții…" value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>

      {isLoading ? (
        <Loading />
      ) : !data || data.content.length === 0 ? (
        <div className="card">
          <EmptyState
            icon={<UsersRound />}
            title={query ? 'Niciun rezultat' : 'Încă nu există discuții'}
            text={query ? 'Încearcă alți termeni de căutare.' : 'Pornește prima conversație din comunitate.'}
          />
        </div>
      ) : (
        <div className="stack">
          {data.content.map((p) => (
            <article key={p.id} className="card card-hover post-card fade-up">
              <div className="post-meta">
                <Avatar name={p.author.displayName} url={p.author.avatarUrl} size="sm" />
                <span style={{ color: 'var(--ink-soft)', fontWeight: 500 }}>{p.author.displayName}</span>
                <span>·</span>
                <span>{timeAgo(p.createdAt)}</span>
                {p.status === 'HIDDEN' && (
                  <span className="chip chip-danger" style={{ marginLeft: 'auto' }}>
                    <EyeOff /> Ascunsă
                  </span>
                )}
              </div>
              <Link to={`/app/forum/${p.id}`} className="stack-sm">
                <h3>{p.title}</h3>
                <p className="muted">{p.excerpt}</p>
              </Link>
              <div className="post-actions">
                <button className={`action ${p.likedByMe ? 'liked' : ''}`} onClick={() => like.mutate(p.id)}>
                  <Heart /> {p.likeCount}
                </button>
                <Link to={`/app/forum/${p.id}`} className="action">
                  <MessageCircle /> {p.commentCount} {p.commentCount === 1 ? 'comentariu' : 'comentarii'}
                </Link>
              </div>
            </article>
          ))}
          <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />
        </div>
      )}

      {editing && (
        <PostEditor
          onClose={() => setEditing(false)}
          onSubmit={async (title, content) => {
            const post = await forumApi.create(title, content);
            queryClient.invalidateQueries({ queryKey: ['posts'] });
            toast('Postarea a fost publicată');
            navigate(`/app/forum/${post.id}`);
          }}
        />
      )}
    </div>
  );
}
