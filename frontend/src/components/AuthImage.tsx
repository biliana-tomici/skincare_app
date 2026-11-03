import { useEffect, useState } from 'react';
import { ImageOff } from 'lucide-react';
import { apiBlob } from '../api/client';

/** Loads an image from an authenticated API endpoint (plain <img src> cannot send the bearer token). */
export function AuthImage({ path, alt }: { path: string; alt: string }) {
  const [src, setSrc] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    let url: string | null = null;
    let cancelled = false;
    apiBlob(path)
      .then((blob) => {
        if (cancelled) return;
        url = URL.createObjectURL(blob);
        setSrc(url);
      })
      .catch(() => !cancelled && setFailed(true));
    return () => {
      cancelled = true;
      if (url) URL.revokeObjectURL(url);
    };
  }, [path]);

  if (failed) {
    return (
      <div style={{ display: 'grid', placeItems: 'center', width: '100%', height: '100%', color: 'var(--muted)' }}>
        <ImageOff size={22} />
      </div>
    );
  }
  if (!src) return <div className="skeleton" style={{ width: '100%', height: '100%', borderRadius: 0 }} />;
  return <img src={src} alt={alt} />;
}
