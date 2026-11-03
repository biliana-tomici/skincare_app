import { Beaker, Droplets, FlaskConical, Leaf, Sparkles, Sun, SprayCan, Waves, ExternalLink } from 'lucide-react';
import type { ReactNode } from 'react';
import type { Condition, Product, ProductCategory } from '../api/types';
import { categoryLabel, categoryTint, concernColor, concernLabel, skinTypeLabel } from '../lib/labels';
import { percent } from '../lib/format';

const categoryIcon: Record<ProductCategory, ReactNode> = {
  CLEANSER: <Waves />,
  TONER: <SprayCan />,
  SERUM: <FlaskConical />,
  MOISTURIZER: <Droplets />,
  SUNSCREEN: <Sun />,
  EXFOLIANT: <Sparkles />,
  MASK: <Leaf />,
  TREATMENT: <Beaker />,
};

export function ConditionBars({ conditions }: { conditions: Condition[] }) {
  if (conditions.length === 0) {
    return (
      <p className="muted small">
        Nu am detectat probleme semnificative. Continuă cu o rutină blândă și protecție solară zilnică.
      </p>
    );
  }
  return (
    <div className="stack">
      {conditions.map((c) => (
        <div key={c.condition} className="stack-sm">
          <div className="row-between small">
            <span style={{ fontWeight: 500 }}>{concernLabel[c.condition]}</span>
            <span className="muted">{percent(c.confidence)}</span>
          </div>
          <div className="bar">
            <span style={{ width: percent(c.confidence), background: concernColor[c.condition] }} />
          </div>
        </div>
      ))}
    </div>
  );
}

export function ProductCard({ product }: { product: Product }) {
  const [from, to] = categoryTint[product.category];
  return (
    <div className="card card-hover" style={{ padding: 16, display: 'flex', flexDirection: 'column' }}>
      <div className="product-art" style={{ background: `linear-gradient(145deg, ${from}, ${to})`, color: '#6f5b4f' }}>
        {product.imageUrl ? <img src={product.imageUrl} alt={product.name} /> : categoryIcon[product.category]}
      </div>
      <div className="tiny muted" style={{ textTransform: 'uppercase', letterSpacing: '.1em' }}>
        {product.brand}
      </div>
      <h4 style={{ marginTop: 4 }}>{product.name}</h4>
      <div className="small muted" style={{ marginTop: 4 }}>
        {categoryLabel[product.category]}
      </div>
      {product.keyIngredients && (
        <p className="small" style={{ marginTop: 10, color: 'var(--ink-soft)' }}>
          {product.keyIngredients}
        </p>
      )}
      <div className="row wrap" style={{ gap: 6, marginTop: 'auto', paddingTop: 14 }}>
        {product.concerns.slice(0, 2).map((c) => (
          <span key={c} className="chip chip-rose">
            {concernLabel[c]}
          </span>
        ))}
        {product.skinTypes.length > 0 && product.skinTypes.length < 5 && (
          <span className="chip chip-sage">{product.skinTypes.map((s) => skinTypeLabel[s]).join(' · ')}</span>
        )}
        {product.productUrl && (
          <a href={product.productUrl} target="_blank" rel="noreferrer" className="icon-btn" style={{ marginLeft: 'auto' }}>
            <ExternalLink />
          </a>
        )}
      </div>
    </div>
  );
}
