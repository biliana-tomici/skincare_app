import { useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, EyeOff, Flag, Heart, MessageCircle, Pencil, Trash2 } from 'lucide-react';
import { forumApi } from '../api/endpoints';
import type { PostDetail, ReportTarget } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { PostEditor, ReportDialog } from '../components/forum';
import { useToast } from '../components/Toast';
import { Avatar, EmptyState, Loading, Spinner } from '../components/ui';
import { formatDate, timeAgo } from '../lib/format';

export function PostPage() {
  const id = Number(useParams().id);
  const { user } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const queryClient = useQueryClient();
  const [comment, setComment] = useState('');
  const [editing, setEditing] = useState(false);
  const [reporting, setReporting] = useState<{ type: ReportTarget; id: number } | null>(null);

  const post = useQuery({ queryKey: ['post', id], queryFn: () => forumApi.post(id) });
  const comments = useQuery({ queryKey: ['comments', id], queryFn: () => forumApi.comments(id) });

  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: ['post', id] });
    queryClient.invalidateQueries({ queryKey: ['comments', id] });
    queryClient.invalidateQueries({ queryKey: ['posts'] });
  };

  const like = useMutation({
    mutationFn: () => forumApi.like(id),
    onSuccess: (res) => {
      queryClient.setQueryData<PostDetail>(['post', id], (old) => old && { ...old, likedByMe: res.liked, likeCount: res.likeCount });
      queryClient.invalidateQueries({ queryKey: ['posts'] });
    },
  });

  const addComment = useMutation({
    mutationFn: (content: string) => forumApi.comment(id, content),
    onSuccess: () => {
      setComment('');
      refresh();
    },
    onError: (err: Error) => toast(err.message, 'error'),
  });

  const removeComment = useMutation({ mutationFn: forumApi.removeComment, onSuccess: refresh });

  const removePost = useMutation({
    mutationFn: () => forumApi.remove(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['posts'] });
      toast('Postarea a fost ștearsă');
      navigate('/app/forum');
    },
  });

  if (post.isLoading) return <Loading />;
  if (!post.data) {
    return (
      <div className="page page-narrow">
        <EmptyState icon={<MessageCircle />} title="Postarea nu există sau a fost ascunsă" action={<Link to="/app/forum" className="btn btn-primary">Înapoi la comunitate</Link>} />
      </div>
    );
  }

  const p = post.data;
  const isAuthor = user?.id === p.author.id;
  const canDelete = isAuthor || user?.role === 'ADMIN';

  const submitComment = (e: FormEvent) => {
    e.preventDefault();
    if (comment.trim()) addComment.mutate(comment.trim());
  };

  return (
    <div className="page page-narrow">
      <Link to="/app/forum" className="btn btn-ghost btn-sm" style={{ marginBottom: 20 }}>
        <ArrowLeft /> Comunitate
      </Link>

      <article className="card stack fade-up" style={{ padding: 32 }}>
        {p.status === 'HIDDEN' && (
          <div className="alert row" style={{ gap: 8 }}>
            <EyeOff size={16} /> Această postare a fost ascunsă de un moderator și este vizibilă doar pentru tine.
          </div>
        )}
        <div className="post-meta">
          <Avatar name={p.author.displayName} url={p.author.avatarUrl} />
          <div>
            <div style={{ color: 'var(--ink)', fontWeight: 500 }}>{p.author.displayName}</div>
            <div className="tiny">
              {formatDate(p.createdAt)}
              {new Date(p.updatedAt).getTime() - new Date(p.createdAt).getTime() > 60_000 && ' · editat'}
            </div>
          </div>
        </div>
        <h1 style={{ fontSize: '2rem' }}>{p.title}</h1>
        <div className="post-body">{p.content}</div>
        <hr className="divider" />
        <div className="row-between wrap">
          <div className="post-actions">
            <button className={`action ${p.likedByMe ? 'liked' : ''}`} onClick={() => like.mutate()}>
              <Heart /> {p.likeCount} {p.likeCount === 1 ? 'apreciere' : 'aprecieri'}
            </button>
            <span className="action" style={{ cursor: 'default' }}>
              <MessageCircle /> {p.commentCount}
            </span>
          </div>
          <div className="row" style={{ gap: 4 }}>
            {isAuthor && (
              <button className="action" onClick={() => setEditing(true)}>
                <Pencil /> Editează
              </button>
            )}
            {canDelete && (
              <button className="action" onClick={() => confirm('Ștergi definitiv această postare?') && removePost.mutate()}>
                <Trash2 /> Șterge
              </button>
            )}
            {!isAuthor && (
              <button className="action" onClick={() => setReporting({ type: 'POST', id: p.id })}>
                <Flag /> Raportează
              </button>
            )}
          </div>
        </div>
      </article>

      <section className="card" style={{ marginTop: 20 }}>
        <h3 style={{ marginBottom: 16 }}>Comentarii</h3>
        {p.status === 'VISIBLE' && (
          <form className="row" style={{ alignItems: 'flex-start', marginBottom: 8 }} onSubmit={submitComment}>
            <Avatar name={user?.displayName ?? ''} url={user?.avatarUrl} />
            <div className="grow stack-sm">
              <textarea
                className="textarea"
                style={{ minHeight: 80 }}
                placeholder="Adaugă un comentariu…"
                maxLength={5000}
                value={comment}
                onChange={(e) => setComment(e.target.value)}
              />
              <button className="btn btn-primary btn-sm" style={{ alignSelf: 'flex-end' }} disabled={!comment.trim() || addComment.isPending}>
                {addComment.isPending ? <Spinner /> : 'Comentează'}
              </button>
            </div>
          </form>
        )}

        {comments.data?.content.length === 0 && <p className="muted small">Niciun comentariu încă. Spune ce crezi!</p>}
        {comments.data?.content.map((c) => (
          <div key={c.id} className="comment">
            <Avatar name={c.author.displayName} url={c.author.avatarUrl} size="sm" />
            <div className="grow">
              <div className="row-between">
                <div className="small">
                  <strong style={{ fontWeight: 500 }}>{c.author.displayName}</strong>
                  <span className="muted"> · {timeAgo(c.createdAt)}</span>
                  {c.status === 'HIDDEN' && <span className="chip chip-danger" style={{ marginLeft: 8, height: 22 }}>Ascuns</span>}
                </div>
                <div className="row" style={{ gap: 0 }}>
                  {(c.author.id === user?.id || user?.role === 'ADMIN') && (
                    <button className="icon-btn" aria-label="Șterge" onClick={() => removeComment.mutate(c.id)}>
                      <Trash2 />
                    </button>
                  )}
                  {c.author.id !== user?.id && (
                    <button className="icon-btn" aria-label="Raportează" onClick={() => setReporting({ type: 'COMMENT', id: c.id })}>
                      <Flag />
                    </button>
                  )}
                </div>
              </div>
              <p style={{ marginTop: 4, whiteSpace: 'pre-wrap', color: 'var(--ink-soft)' }}>{c.content}</p>
            </div>
          </div>
        ))}
      </section>

      {editing && (
        <PostEditor
          initial={{ title: p.title, content: p.content }}
          onClose={() => setEditing(false)}
          onSubmit={async (title, content) => {
            await forumApi.update(id, title, content);
            refresh();
            toast('Postarea a fost actualizată');
          }}
        />
      )}
      {reporting && <ReportDialog targetType={reporting.type} targetId={reporting.id} onClose={() => setReporting(null)} />}
    </div>
  );
}
