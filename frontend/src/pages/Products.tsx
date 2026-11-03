import { useEffect, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Search, ShoppingBag } from 'lucide-react';
import { productApi, type ProductFilters } from '../api/endpoints';
import type { ProductCategory, SkinConcern, SkinType } from '../api/types';
import { ProductCard } from '../components/skin';
import { EmptyState, Loading, Pagination } from '../components/ui';
import { CATEGORIES, CONCERNS, SKIN_TYPES, categoryLabel, concernLabel, skinTypeLabel } from '../lib/labels';

export function Products() {
  const [filters, setFilters] = useState<ProductFilters>({ page: 0 });
  const [search, setSearch] = useState('');

  useEffect(() => {
    const timer = setTimeout(() => setFilters((f) => ({ ...f, q: search.trim(), page: 0 })), 300);
    return () => clearTimeout(timer);
  }, [search]);

  const { data, isLoading } = useQuery({ queryKey: ['products', filters], queryFn: () => productApi.list(filters) });

  const toggle = <K extends 'skinType' | 'concern' | 'category'>(key: K, value: ProductFilters[K]) =>
    setFilters((f) => ({ ...f, [key]: f[key] === value ? '' : value, page: 0 }));

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <span className="eyebrow">Catalog</span>
          <h1 style={{ marginTop: 10 }}>Produse recomandate</h1>
          <p>O selecție de produse populare, filtrabile după tipul de ten și problema pe care vrei s-o tratezi.</p>
        </div>
      </div>

      <div className="card stack" style={{ marginBottom: 28 }}>
        <div className="input-icon">
          <Search />
          <input className="input" placeholder="Caută după nume sau brand…" value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
        <FilterRow label="Ten" values={SKIN_TYPES} labels={skinTypeLabel} active={filters.skinType} onPick={(v: SkinType) => toggle('skinType', v)} />
        <FilterRow label="Problemă" values={CONCERNS} labels={concernLabel} active={filters.concern} onPick={(v: SkinConcern) => toggle('concern', v)} />
        <FilterRow label="Categorie" values={CATEGORIES} labels={categoryLabel} active={filters.category} onPick={(v: ProductCategory) => toggle('category', v)} />
      </div>

      {isLoading ? (
        <Loading />
      ) : !data || data.content.length === 0 ? (
        <div className="card">
          <EmptyState icon={<ShoppingBag />} title="Niciun produs găsit" text="Încearcă să elimini unele filtre." />
        </div>
      ) : (
        <>
          <div className="grid grid-auto">
            {data.content.map((p) => (
              <ProductCard key={p.id} product={p} />
            ))}
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={(page) => setFilters((f) => ({ ...f, page }))} />
        </>
      )}
    </div>
  );
}

function FilterRow<T extends string>({
  label,
  values,
  labels,
  active,
  onPick,
}: {
  label: string;
  values: T[];
  labels: Record<T, string>;
  active?: T | '';
  onPick: (value: T) => void;
}) {
  return (
    <div className="row wrap" style={{ gap: 8 }}>
      <span className="small muted" style={{ width: 80 }}>
        {label}
      </span>
      {values.map((v) => (
        <button key={v} className={`chip chip-button ${active === v ? 'active' : ''}`} onClick={() => onPick(v)}>
          {labels[v]}
        </button>
      ))}
    </div>
  );
}
