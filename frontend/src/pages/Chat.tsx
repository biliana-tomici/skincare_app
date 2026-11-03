import { useEffect, useRef, useState, type KeyboardEvent } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowUp, MessageSquare, Plus, Sparkles, Trash2 } from 'lucide-react';
import { chatApi } from '../api/endpoints';
import type { ChatMessage } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { useToast } from '../components/Toast';
import { Avatar, RichText } from '../components/ui';

const suggestions = [
  'Care este ordinea corectă a produselor dimineața?',
  'Pot folosi retinol și vitamina C în aceeași rutină?',
  'Ce ingrediente ajută la porii dilatați?',
  'Cum îmi construiesc o rutină simplă pentru ten sensibil?',
];

export function Chat() {
  const params = useParams();
  const activeId = params.id ? Number(params.id) : null;
  const navigate = useNavigate();
  const toast = useToast();
  const queryClient = useQueryClient();
  const { user } = useAuth();
  const [draft, setDraft] = useState('');
  const [pending, setPending] = useState<string | null>(null);
  const bottomRef = useRef<HTMLDivElement>(null);
  const textareaRef = useRef<HTMLTextAreaElement>(null);

  const conversations = useQuery({ queryKey: ['conversations'], queryFn: chatApi.conversations });
  const messages = useQuery({
    queryKey: ['messages', activeId],
    queryFn: () => chatApi.messages(activeId!),
    enabled: activeId !== null,
  });

  const send = useMutation({
    mutationFn: async (content: string) => {
      const id = activeId ?? (await chatApi.create()).id;
      const exchange = await chatApi.send(id, content);
      return { id, exchange };
    },
    onMutate: (content) => setPending(content),
    onSuccess: ({ id, exchange }) => {
      queryClient.setQueryData<ChatMessage[]>(['messages', id], (old = []) => [
        ...old,
        exchange.userMessage,
        exchange.assistantMessage,
      ]);
      queryClient.invalidateQueries({ queryKey: ['conversations'] });
      if (id !== activeId) navigate(`/app/chat/${id}`, { replace: activeId !== null });
    },
    onError: (err: Error, content) => {
      toast(err.message, 'error');
      setDraft(content);
    },
    onSettled: () => setPending(null),
  });

  const remove = useMutation({
    mutationFn: chatApi.remove,
    onSuccess: (_, id) => {
      queryClient.invalidateQueries({ queryKey: ['conversations'] });
      if (id === activeId) navigate('/app/chat');
    },
  });

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages.data, pending]);

  useEffect(() => {
    const el = textareaRef.current;
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = `${el.scrollHeight}px`;
  }, [draft]);

  const submit = (text = draft) => {
    const content = text.trim();
    if (!content || send.isPending) return;
    setDraft('');
    send.mutate(content);
  };

  const onKeyDown = (e: KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      submit();
    }
  };

  const list = activeId !== null ? (messages.data ?? []) : [];
  const showWelcome = list.length === 0 && !pending && !messages.isLoading;

  return (
    <div className="chat">
      <aside className="chat-list">
        <div style={{ padding: '24px 16px 12px' }}>
          <button className="btn btn-outline btn-block" onClick={() => navigate('/app/chat')}>
            <Plus /> Conversație nouă
          </button>
        </div>
        <div className="nav-label" style={{ paddingLeft: 24 }}>Recente</div>
        <div className="chat-list-items">
          {conversations.data?.content.map((c) => (
            <div
              key={c.id}
              className={`chat-item ${c.id === activeId ? 'active' : ''}`}
              onClick={() => navigate(`/app/chat/${c.id}`)}
            >
              <MessageSquare size={15} style={{ flexShrink: 0, color: 'var(--muted)' }} />
              <span className="truncate grow">{c.title}</span>
              <button
                className="icon-btn"
                aria-label="Șterge conversația"
                onClick={(e) => {
                  e.stopPropagation();
                  remove.mutate(c.id);
                }}
              >
                <Trash2 />
              </button>
            </div>
          ))}
          {conversations.data?.content.length === 0 && (
            <p className="small muted" style={{ padding: '8px 12px' }}>
              Conversațiile tale vor apărea aici.
            </p>
          )}
        </div>
      </aside>

      <section className="chat-main">
        <div className="chat-messages">
          {showWelcome ? (
            <div className="chat-inner" style={{ alignItems: 'center', textAlign: 'center', paddingTop: '8vh' }}>
              <div className="bot-avatar" style={{ width: 56, height: 56 }}>
                <Sparkles style={{ width: 24, height: 24 }} />
              </div>
              <h1 style={{ fontSize: '2rem' }}>Cu ce te pot ajuta azi?</h1>
              <p className="muted" style={{ maxWidth: 460 }}>
                Sunt asistentul tău de skincare. Țin cont de rezultatul ultimei tale analize când îți răspund.
              </p>
              <div className="suggestions" style={{ marginTop: 16 }}>
                {suggestions.map((s) => (
                  <button key={s} className="suggestion" onClick={() => submit(s)}>
                    {s}
                  </button>
                ))}
              </div>
            </div>
          ) : (
            <div className="chat-inner">
              {list.map((m) =>
                m.role === 'USER' ? (
                  <div key={m.id} className="msg msg-user">
                    <Avatar name={user?.displayName ?? ''} url={user?.avatarUrl} size="sm" />
                    <div className="msg-bubble">{m.content}</div>
                  </div>
                ) : (
                  <div key={m.id} className="msg msg-assistant">
                    <span className="bot-avatar">
                      <Sparkles />
                    </span>
                    <div className="msg-bubble">
                      <RichText text={m.content} />
                    </div>
                  </div>
                ),
              )}
              {pending && (
                <>
                  <div className="msg msg-user">
                    <Avatar name={user?.displayName ?? ''} url={user?.avatarUrl} size="sm" />
                    <div className="msg-bubble">{pending}</div>
                  </div>
                  <div className="msg msg-assistant">
                    <span className="bot-avatar">
                      <Sparkles />
                    </span>
                    <div className="msg-bubble">
                      <span className="typing">
                        <span />
                        <span />
                        <span />
                      </span>
                    </div>
                  </div>
                </>
              )}
              <div ref={bottomRef} />
            </div>
          )}
        </div>

        <div className="composer-wrap">
          <div className="composer">
            <textarea
              ref={textareaRef}
              rows={1}
              placeholder="Scrie o întrebare despre îngrijirea pielii…"
              value={draft}
              maxLength={4000}
              onChange={(e) => setDraft(e.target.value)}
              onKeyDown={onKeyDown}
            />
            <button
              className="btn btn-primary"
              style={{ width: 42, padding: 0 }}
              disabled={!draft.trim() || send.isPending}
              onClick={() => submit()}
              aria-label="Trimite"
            >
              <ArrowUp />
            </button>
          </div>
          <p className="tiny muted center" style={{ marginTop: 10 }}>
            Răspunsurile sunt generate de AI și nu înlocuiesc sfatul unui dermatolog.
          </p>
        </div>
      </section>
    </div>
  );
}
