import { useEffect, useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Pencil, Plus, Search, Trash2 } from 'lucide-react';
import { ApiError } from '../../api/client';
import { adminApi } from '../../api/endpoints';
import type { Product, ProductInput } from '../../api/types';
import { useToast } from '../../components/Toast';
import { Loading, Modal, Pagination, Spinner } from '../../components/ui';
import { CATEGORIES, CONCERNS, SKIN_TYPES, categoryLabel, concernLabel, skinTypeLabel } from '../../lib/labels';

const empty: ProductInput = {
  name: '',
  brand: '',
  category: 'SERUM',
  description: '',
  keyIngredients: '',
  imageUrl: '',
  productUrl: '',
  active: true,
  skinTypes: [],
  concerns: [],
};

export function AdminProducts() {
  const toast = useToast();
  const queryClient = useQueryClient();
  const [search, setSearch] = useState('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<Product | 'new' | null>(null);

  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery(search.trim());
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [search]);

  const { data, isLoading } = useQuery({ queryKey: ['admin', 'products', query, page], queryFn: () => adminApi.products(query, page) });

  const remove = useMutation({
    mutationFn: adminApi.deleteProduct,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'products'] });
      queryClient.invalidateQueries({ queryKey: ['products'] });
      toast('Produs șters');
    },
  });

  return (
    <div className="card">
      <div className="row-between wrap" style={{ marginBottom: 20 }}>
        <div className="input-icon" style={{ maxWidth: 360, flex: 1 }}>
          <Search />
          <input className="input" placeholder="Caută produse…" value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
        <button className="btn btn-primary" onClick={() => setEditing('new')}>
          <Plus /> Produs nou
        </button>
      </div>

      {isLoading || !data ? (
        <Loading />
      ) : (
        <>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Produs</th>
                  <th>Categorie</th>
                  <th>Potrivit pentru</th>
                  <th>Stare</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {data.content.map((p) => (
                  <tr key={p.id}>
                    <td>
                      <div style={{ fontWeight: 500 }}>{p.name}</div>
                      <div className="tiny muted">{p.brand}</div>
                    </td>
                    <td className="small">{categoryLabel[p.category]}</td>
                    <td className="small muted" style={{ maxWidth: 280 }}>
                      {[...p.skinTypes.map((s) => skinTypeLabel[s]), ...p.concerns.map((c) => concernLabel[c])].join(', ') || '—'}
                    </td>
                    <td>
                      <span className={`chip ${p.active ? 'chip-sage' : ''}`}>{p.active ? 'Activ' : 'Inactiv'}</span>
                    </td>
                    <td>
                      <div className="row" style={{ gap: 0, justifyContent: 'flex-end' }}>
                        <button className="icon-btn" title="Editează" onClick={() => setEditing(p)}>
                          <Pencil />
                        </button>
                        <button className="icon-btn" title="Șterge" onClick={() => confirm(`Ștergi produsul „${p.name}”?`) && remove.mutate(p.id)}>
                          <Trash2 />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}

      {editing && <ProductForm product={editing === 'new' ? null : editing} onClose={() => setEditing(null)} />}
    </div>
  );
}

function ProductForm({ product, onClose }: { product: Product | null; onClose: () => void }) {
  const toast = useToast();
  const queryClient = useQueryClient();
  const [form, setForm] = useState<ProductInput>(product ? { ...empty, ...product } : empty);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const set = <K extends keyof ProductInput>(key: K, value: ProductInput[K]) => setForm((f) => ({ ...f, [key]: value }));
  const toggleIn = <T,>(list: T[], value: T) => (list.includes(value) ? list.filter((v) => v !== value) : [...list, value]);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setErrors({});
    setError(null);
    const body: ProductInput = {
      ...form,
      description: form.description || null,
      keyIngredients: form.keyIngredients || null,
      imageUrl: form.imageUrl || null,
      productUrl: form.productUrl || null,
    };
    try {
      if (product) await adminApi.updateProduct(product.id, body);
      else await adminApi.createProduct(body);
      queryClient.invalidateQueries({ queryKey: ['admin', 'products'] });
      queryClient.invalidateQueries({ queryKey: ['products'] });
      toast(product ? 'Produs actualizat' : 'Produs adăugat');
      onClose();
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length) setErrors(err.fieldErrors);
      else setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title={product ? 'Editează produsul' : 'Produs nou'} onClose={onClose} width={680}>
      <form className="stack" onSubmit={submit}>
        {error && <div className="alert">{error}</div>}
        <div className="grid grid-2">
          <div className="field">
            <label>Nume</label>
            <input className="input" required maxLength={200} value={form.name} onChange={(e) => set('name', e.target.value)} />
            {errors.name && <span className="error">{errors.name}</span>}
          </div>
          <div className="field">
            <label>Brand</label>
            <input className="input" required maxLength={100} value={form.brand} onChange={(e) => set('brand', e.target.value)} />
          </div>
          <div className="field">
            <label>Categorie</label>
            <select className="select" value={form.category} onChange={(e) => set('category', e.target.value as ProductInput['category'])}>
              {CATEGORIES.map((c) => (
                <option key={c} value={c}>
                  {categoryLabel[c]}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Ingrediente cheie</label>
            <input className="input" maxLength={1000} value={form.keyIngredients ?? ''} onChange={(e) => set('keyIngredients', e.target.value)} />
          </div>
        </div>
        <div className="field">
          <label>Descriere</label>
          <textarea className="textarea" style={{ minHeight: 80 }} maxLength={2000} value={form.description ?? ''} onChange={(e) => set('description', e.target.value)} />
        </div>
        <div className="grid grid-2">
          <div className="field">
            <label>URL imagine</label>
            <input className="input" type="url" value={form.imageUrl ?? ''} onChange={(e) => set('imageUrl', e.target.value)} />
            {errors.imageUrl && <span className="error">{errors.imageUrl}</span>}
          </div>
          <div className="field">
            <label>URL produs</label>
            <input className="input" type="url" value={form.productUrl ?? ''} onChange={(e) => set('productUrl', e.target.value)} />
            {errors.productUrl && <span className="error">{errors.productUrl}</span>}
          </div>
        </div>
        <div className="field">
          <label>Tipuri de ten</label>
          <div className="row wrap" style={{ gap: 8 }}>
            {SKIN_TYPES.map((s) => (
              <button type="button" key={s} className={`chip chip-button ${form.skinTypes.includes(s) ? 'active' : ''}`} onClick={() => set('skinTypes', toggleIn(form.skinTypes, s))}>
                {skinTypeLabel[s]}
              </button>
            ))}
          </div>
        </div>
        <div className="field">
          <label>Probleme vizate</label>
          <div className="row wrap" style={{ gap: 8 }}>
            {CONCERNS.map((c) => (
              <button type="button" key={c} className={`chip chip-button ${form.concerns.includes(c) ? 'active' : ''}`} onClick={() => set('concerns', toggleIn(form.concerns, c))}>
                {concernLabel[c]}
              </button>
            ))}
          </div>
        </div>
        <label className="row small" style={{ gap: 8, cursor: 'pointer' }}>
          <input type="checkbox" checked={form.active} onChange={(e) => set('active', e.target.checked)} /> Activ (vizibil în catalog și recomandări)
        </label>
        <div className="row" style={{ justifyContent: 'flex-end' }}>
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Renunță
          </button>
          <button className="btn btn-primary" disabled={busy}>
            {busy ? <Spinner /> : 'Salvează'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
