import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ChevronLeft, ChevronRight, SearchX, X } from 'lucide-react';
import { api } from '../api';
import { Empty, ProductCard, ProductSkeleton } from '../components/ui';
import { Reveal } from '../components/motion';

const SORTS = [
  ['', 'Featured'],
  ['rating', 'Top rated'],
  ['price_asc', 'Price: low to high'],
  ['price_desc', 'Price: high to low'],
  ['name', 'Name: A to Z'],
  ['newest', 'Newest'],
];

export default function Products() {
  const [params, setParams] = useSearchParams();
  const [categories, setCategories] = useState([]);
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [priceDraft, setPriceDraft] = useState({ min: params.get('minPrice') || '', max: params.get('maxPrice') || '' });

  const filters = {
    search: params.get('search') || '',
    category: params.get('category') || '',
    minPrice: params.get('minPrice') || '',
    maxPrice: params.get('maxPrice') || '',
    inStock: params.get('inStock') === 'true',
    sort: params.get('sort') || '',
    page: Number(params.get('page') || 0),
  };

  const update = (changes) => {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([k, v]) => (v === '' || v === false || v === null ? next.delete(k) : next.set(k, v)));
    if (!('page' in changes)) next.delete('page');
    setParams(next);
  };

  useEffect(() => { api.categories().then(setCategories).catch(() => {}); }, []);

  useEffect(() => {
    setData(null); setError('');
    api.products({ ...filters, inStock: filters.inStock || undefined, size: 12 })
      .then(setData).catch((e) => { setError(e.message); setData({ content: [], totalElements: 0, totalPages: 0 }); });
    setPriceDraft({ min: filters.minPrice, max: filters.maxPrice });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [params.toString()]);

  const applyPrice = (e) => {
    e.preventDefault();
    update({ minPrice: priceDraft.min, maxPrice: priceDraft.max });
  };

  const active = [
    filters.search && ['search', `“${filters.search}”`],
    filters.category && ['category', filters.category],
    filters.minPrice && ['minPrice', `Min EGP ${filters.minPrice}`],
    filters.maxPrice && ['maxPrice', `Max EGP ${filters.maxPrice}`],
    filters.inStock && ['inStock', 'In stock'],
  ].filter(Boolean);

  return (
    <div className="container">
      <div className="page-title">
        <h1>{filters.category ? <>{filters.category}<em className="serif-i">.</em></> : filters.search ? <>Results for <em>“{filters.search}”</em></> : <>The <em>whole</em> shop</>}</h1>
        <p>Find something worth keeping. Filter, sort and dig in.</p>
      </div>

      <div className="catalog" style={{ marginTop: 24 }}>
        <aside className="filters">
          <h4>Category</h4>
          <div className="cat-list">
            <button className={!filters.category ? 'active' : ''} onClick={() => update({ category: '' })}>All categories</button>
            {categories.map((c) => (
              <button key={c} className={filters.category === c ? 'active' : ''} onClick={() => update({ category: c })}>{c}</button>
            ))}
          </div>

          <h4>Price range</h4>
          <form onSubmit={applyPrice}>
            <div className="price-row">
              <input className="input" type="number" min="0" placeholder="Min" value={priceDraft.min}
                onChange={(e) => setPriceDraft({ ...priceDraft, min: e.target.value })} aria-label="Minimum price" />
              <span className="muted">–</span>
              <input className="input" type="number" min="0" placeholder="Max" value={priceDraft.max}
                onChange={(e) => setPriceDraft({ ...priceDraft, max: e.target.value })} aria-label="Maximum price" />
            </div>
            <button className="btn btn-ghost btn-sm btn-block" style={{ marginTop: 10 }}>Apply price</button>
          </form>

          <h4>Availability</h4>
          <label className="check">
            <input type="checkbox" checked={filters.inStock} onChange={(e) => update({ inStock: e.target.checked ? 'true' : '' })} />
            In stock only
          </label>
        </aside>

        <section>
          <div className="toolbar">
            <span className="result-count" data-testid="result-count">
              {data ? `${data.totalElements} product${data.totalElements === 1 ? '' : 's'}` : 'Loading…'}
            </span>
            <select className="select" style={{ width: 220 }} value={filters.sort} onChange={(e) => update({ sort: e.target.value })} aria-label="Sort">
              {SORTS.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
            </select>
          </div>

          {active.length > 0 && (
            <div className="active-filters">
              {active.map(([key, label]) => (
                <span key={key} className="chip chip-primary" onClick={() => update({ [key]: '' })}>{label} <X size={12} /></span>
              ))}
              <span className="chip chip-gray" onClick={() => setParams({})}>Clear all</span>
            </div>
          )}

          {error && <div className="alert alert-error">{error}</div>}

          {!data ? (
            <div className="product-grid">{Array.from({ length: 6 }).map((_, i) => <ProductSkeleton key={i} />)}</div>
          ) : data.content.length === 0 ? (
            <Empty icon={<SearchX size={32} />} title="No products found" text="Try a different search term or remove some filters."
              action={<button className="btn btn-primary" onClick={() => setParams({})}>Clear filters</button>} />
          ) : (
            <>
              <div className="product-grid">
                {data.content.map((p, i) => <Reveal key={p.id} delay={(i % 3) * 80}><ProductCard product={p} /></Reveal>)}
              </div>
              {data.totalPages > 1 && (
                <div className="pagination">
                  <button disabled={filters.page === 0} onClick={() => update({ page: filters.page - 1 })} aria-label="Previous page"><ChevronLeft size={16} /></button>
                  {Array.from({ length: data.totalPages }).map((_, i) => (
                    <button key={i} className={i === filters.page ? 'active' : ''} onClick={() => update({ page: i || '' })}>{i + 1}</button>
                  ))}
                  <button disabled={data.last} onClick={() => update({ page: filters.page + 1 })} aria-label="Next page"><ChevronRight size={16} /></button>
                </div>
              )}
            </>
          )}
        </section>
      </div>
    </div>
  );
}
