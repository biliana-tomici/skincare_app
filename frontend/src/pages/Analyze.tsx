import { useEffect, useRef, useState, type DragEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, ImagePlus, RefreshCw, ScanFace, ShieldCheck } from 'lucide-react';
import { analysisApi } from '../api/endpoints';
import { useToast } from '../components/Toast';

const MAX_SIZE = 10 * 1024 * 1024;
const ACCEPTED = ['image/jpeg', 'image/png', 'image/webp'];

const tips = [
  'Folosește lumină naturală, din față, fără umbre puternice.',
  'Fără machiaj și fără filtre — pielea trebuie să fie vizibilă.',
  'Încadrează toată fața, privind direct spre cameră.',
  'Dați la o parte părul de pe frunte și obraji.',
];

export function Analyze() {
  const navigate = useNavigate();
  const toast = useToast();
  const queryClient = useQueryClient();
  const inputRef = useRef<HTMLInputElement>(null);
  const [file, setFile] = useState<File | null>(null);
  const [preview, setPreview] = useState<string | null>(null);
  const [drag, setDrag] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!file) return;
    const url = URL.createObjectURL(file);
    setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);

  const mutation = useMutation({
    mutationFn: analysisApi.create,
    onSuccess: (analysis) => {
      queryClient.invalidateQueries({ queryKey: ['analyses'] });
      queryClient.setQueryData(['analysis', analysis.id], analysis);
      toast('Analiza este gata!');
      navigate(`/app/analyses/${analysis.id}`);
    },
    onError: (err: Error) => setError(err.message),
  });

  const pick = (candidate?: File) => {
    setError(null);
    if (!candidate) return;
    if (!ACCEPTED.includes(candidate.type)) return setError('Acceptăm doar imagini JPEG, PNG sau WEBP.');
    if (candidate.size > MAX_SIZE) return setError('Imaginea depășește 10 MB.');
    setFile(candidate);
  };

  const onDrop = (e: DragEvent) => {
    e.preventDefault();
    setDrag(false);
    pick(e.dataTransfer.files[0]);
  };

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <span className="eyebrow">Analiză AI</span>
          <h1 style={{ marginTop: 10 }}>Hai să-ți cunoaștem pielea</h1>
          <p>Încarcă o fotografie clară a feței. Modelul va identifica tipul de ten și posibilele probleme.</p>
        </div>
      </div>

      <div className="grid split-wide-left">
        <div className="card">
          {preview ? (
            <div className="stack">
              <div className="preview" style={{ maxWidth: 420, margin: '0 auto', width: '100%' }}>
                <img src={preview} alt="Previzualizare" />
                {mutation.isPending && (
                  <>
                    <div className="preview-overlay" />
                    <div className="scan-line" />
                    <div style={{ position: 'absolute', bottom: 20, left: 0, right: 0, textAlign: 'center', color: '#fff' }}>
                      <div className="serif" style={{ fontSize: '1.2rem' }}>Analizăm pielea…</div>
                      <div className="tiny" style={{ opacity: 0.85 }}>Durează doar câteva secunde</div>
                    </div>
                  </>
                )}
              </div>
              {error && <div className="alert">{error}</div>}
              <div className="row" style={{ justifyContent: 'center' }}>
                <button className="btn btn-outline" disabled={mutation.isPending} onClick={() => inputRef.current?.click()}>
                  <RefreshCw /> Altă fotografie
                </button>
                <button className="btn btn-rose" disabled={mutation.isPending} onClick={() => file && mutation.mutate(file)}>
                  <ScanFace /> {mutation.isPending ? 'Se analizează…' : 'Pornește analiza'}
                </button>
              </div>
            </div>
          ) : (
            <div
              className={`dropzone ${drag ? 'drag' : ''}`}
              onClick={() => inputRef.current?.click()}
              onDragOver={(e) => {
                e.preventDefault();
                setDrag(true);
              }}
              onDragLeave={() => setDrag(false)}
              onDrop={onDrop}
              role="button"
              tabIndex={0}
            >
              <div className="empty-icon" style={{ margin: '0 auto 16px', width: 64, height: 64 }}>
                <ImagePlus />
              </div>
              <h3>Trage fotografia aici</h3>
              <p className="muted small" style={{ marginTop: 6 }}>
                sau <span style={{ color: 'var(--rose-600)', fontWeight: 500 }}>alege un fișier</span> · JPEG, PNG, WEBP · max 10 MB
              </p>
              {error && (
                <div className="alert" style={{ marginTop: 16 }}>
                  {error}
                </div>
              )}
            </div>
          )}
          <input
            ref={inputRef}
            type="file"
            accept={ACCEPTED.join(',')}
            hidden
            onChange={(e) => {
              pick(e.target.files?.[0]);
              e.target.value = '';
            }}
          />
        </div>

        <div className="stack">
          <div className="card card-soft">
            <h3 style={{ marginBottom: 16 }}>Pentru un rezultat precis</h3>
            <ul className="tips">
              {tips.map((t) => (
                <li key={t} className="small">
                  <CheckCircle2 /> {t}
                </li>
              ))}
            </ul>
          </div>
          <div className="card row" style={{ gap: 14, alignItems: 'flex-start' }}>
            <ShieldCheck size={22} color="var(--sage)" style={{ flexShrink: 0 }} />
            <p className="small muted">
              Fotografia ta este privată — o vezi doar tu și o poți șterge oricând din istoric. Rezultatul are scop
              informativ și nu reprezintă un diagnostic medical.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
