import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, ArrowUpRight, BadgePercent, Plus, RotateCcw, ShieldCheck, Truck } from 'lucide-react';
import { api, money, unsplash } from '../api';
import { useCart } from '../context/CartContext';
import { Img, ProductCard, ProductSkeleton } from '../components/ui';
import { CountUp, Reveal, useCountdownToMidnight } from '../components/motion';

const CATEGORY_PHOTOS = {
  Electronics: '1517336714731-489689fd1ca8',
  Footwear: '1542291026-7eec264c27ff',
  Accessories: '1572635196237-14b3f281503f',
  Fashion: '1591047139829-d91aecb6caea',
  Beauty: '1585386959984-a4155224a1ad',
  'Home & Living': '1592078615290-033ee584e267',
};

export default function Home() {
  const [featured, setFeatured] = useState(null);
  const [premium, setPremium] = useState(null);
  const [total, setTotal] = useState(0);
  const [error, setError] = useState('');

  useEffect(() => {
    api.products({ sort: 'rating', size: 8, inStock: true })
      .then((r) => { setFeatured(r.content); }).catch((e) => setError(e.message));
    api.products({ sort: 'price_desc', size: 4, inStock: true }).then((r) => setPremium(r.content)).catch(() => setPremium([]));
    api.products({ size: 1 }).then((r) => setTotal(r.totalElements)).catch(() => {});
  }, []);

  return (
    <>
      <Hero slides={featured?.slice(0, 5)} total={total} />

      <div className="container">
        <Reveal className="perks">
          {[
            [Truck, 'Free shipping', 'On every order over EGP 2,500'],
            [RotateCcw, '30-day returns', 'Changed your mind? No problem'],
            [ShieldCheck, 'Secure checkout', 'Your data stays yours'],
            [BadgePercent, 'Member codes', 'Exclusive coupon drops'],
          ].map(([Icon, title, text]) => (
            <div className="perk" key={title}>
              <span className="perk-icon"><Icon size={20} /></span>
              <div><b>{title}</b><span>{text}</span></div>
            </div>
          ))}
        </Reveal>
      </div>

      <CategoryIndex />

      <section className="section" style={{ paddingTop: 0 }}>
        <div className="container">
          <Reveal className="section-head">
            <div><div className="eyebrow">Top rated right now</div><h2>Customer <em>favourites</em></h2></div>
            <Link to="/products?sort=rating" className="btn btn-ghost arrow-move">See all <ArrowRight size={16} /></Link>
          </Reveal>
          {error && <div className="alert alert-error">{error}</div>}
          <div className="product-grid">
            {featured ? featured.map((p, i) => (
              <Reveal key={p.id} delay={(i % 4) * 90}><ProductCard product={p} index={i + 1} /></Reveal>
            )) : Array.from({ length: 8 }).map((_, i) => <ProductSkeleton key={i} />)}
          </div>
        </div>
      </section>

      <DailySpotlight />

      <section className="section">
        <div className="container">
          <Reveal className="promo">
            <span className="ring" />
            <div>
              <div className="eyebrow">First order?</div>
              <h2>Take <em>10% off</em> your first haul.</h2>
              <p>Create a free account and use <span className="code-tag">WELCOME10</span> at checkout. Orders over EGP 2,500 ship free.</p>
            </div>
            <Link to="/register" className="btn btn-primary btn-lg arrow-move">Create account <ArrowRight size={18} /></Link>
          </Reveal>
        </div>
      </section>

      <section className="section" style={{ paddingTop: 0 }}>
        <div className="container">
          <Reveal className="section-head">
            <div><div className="eyebrow">Investment pieces</div><h2>Worth the <em>upgrade</em></h2></div>
          </Reveal>
          <div className="product-grid">
            {premium ? premium.map((p, i) => (
              <Reveal key={p.id} delay={i * 90}><ProductCard product={p} /></Reveal>
            )) : Array.from({ length: 4 }).map((_, i) => <ProductSkeleton key={i} />)}
          </div>
        </div>
      </section>
    </>
  );
}

/* ---------- Hero with live product slideshow ---------- */
function Hero({ slides, total }) {
  const { add } = useCart();
  const [i, setI] = useState(0);
  const count = slides?.length || 0;

  useEffect(() => {
    if (!count) return;
    const t = setInterval(() => setI((x) => (x + 1) % count), 4500);
    return () => clearInterval(t);
  }, [count]);

  const current = slides?.[i];

  return (
    <section className="hero">
      <div className="container hero-grid">
        <div>
          <div className="eyebrow">New season · Edition 2026</div>
          <h1>Goods worth <em>keeping,</em><br />delivered <span className="hl">fast.</span></h1>
          <p className="lead">A small, obsessively chosen shop for tech, style and home. Fewer things, better made — and shipped within 24 hours.</p>
          <div className="hero-cta">
            <Link to="/products" className="btn btn-primary btn-lg arrow-move">Shop the collection <ArrowRight size={18} /></Link>
            <Link to="/products?category=Electronics" className="btn btn-ghost btn-lg">Explore tech</Link>
          </div>
          <div className="hero-meta">
            <div><b><CountUp value={total || 0} /></b><span>Products in the shop</span></div>
            <div><b>6</b><span>Curated categories</span></div>
            <div><b><CountUp value={2500} format={(n) => Math.round(n).toLocaleString('en-US')} /></b><span>EGP free-shipping line</span></div>
          </div>
        </div>

        <div className="showcase">
          <Sticker />
          <div className="showcase-frame">
            {slides ? slides.map((p, idx) => (
              <div key={p.id} className={`showcase-slide ${idx === i ? 'active' : ''}`}>
                <Img src={p.imageUrl.replace('w=800', 'w=1100')} alt={p.name} />
              </div>
            )) : <div className="skeleton" style={{ position: 'absolute', inset: 0, borderRadius: 0 }} />}
          </div>
          {current && (
            <div className="showcase-card" key={current.id}>
              <div className="info">
                <small>{current.category}</small>
                <Link to={`/products/${current.id}`}><b>{current.name}</b></Link>
                <div className="p">{money(current.price)}</div>
              </div>
              <button className="icon-btn" style={{ background: 'var(--lime)' }} onClick={() => add(current, 1)} aria-label={`Add ${current.name} to cart`}><Plus size={18} /></button>
            </div>
          )}
          {count > 1 && (
            <div className="showcase-dots">
              {slides.map((p, idx) => <button key={p.id} className={idx === i ? 'active' : ''} onClick={() => setI(idx)} aria-label={`Show ${p.name}`} />)}
            </div>
          )}
        </div>
      </div>
    </section>
  );
}

function Sticker() {
  return (
    <>
      <svg className="sticker" viewBox="0 0 120 120" aria-hidden="true">
        <defs><path id="circ" d="M60,60 m-46,0 a46,46 0 1,1 92,0 a46,46 0 1,1 -92,0" /></defs>
        <circle cx="60" cy="60" r="59" fill="#c8f031" stroke="#141413" strokeWidth="1.5" />
        <text fontFamily="JetBrains Mono, monospace" fontSize="10.5" fontWeight="700" letterSpacing="2.2" fill="#141413">
          <textPath href="#circ">FREE SHIPPING · 30-DAY RETURNS · NEW IN ·</textPath>
        </text>
        <circle cx="60" cy="60" r="27" fill="#e2562f" stroke="#141413" strokeWidth="1.5" />
        <text x="60" y="69" textAnchor="middle" fontSize="26" fill="#fff">✺</text>
      </svg>
    </>
  );
}

/* ---------- Category index with cursor-following preview ---------- */
function CategoryIndex() {
  const [cats, setCats] = useState([]);
  const [counts, setCounts] = useState({});
  const [hover, setHover] = useState(null);
  const [pos, setPos] = useState({ x: 0, y: 0 });

  useEffect(() => {
    api.categories().then((list) => {
      setCats(list);
      list.forEach((c) => api.products({ category: c, size: 1 })
        .then((r) => setCounts((prev) => ({ ...prev, [c]: r.totalElements }))).catch(() => {}));
    }).catch(() => {});
  }, []);

  return (
    <section className="section">
      <div className="container">
        <Reveal className="section-head">
          <div><div className="eyebrow">The index</div><h2>Shop by <em>category</em></h2></div>
          <p className="muted" style={{ maxWidth: 320 }}>Hover a row for a peek. Every category is stocked and ready to ship.</p>
        </Reveal>
        <div className="cat-index" onMouseMove={(e) => setPos({ x: e.clientX, y: e.clientY })} onMouseLeave={() => setHover(null)}>
          {cats.map((c, idx) => (
            <Reveal key={c} delay={idx * 60}>
              <Link to={`/products?category=${encodeURIComponent(c)}`} className="cat-row" onMouseEnter={() => setHover(c)}>
                <span className="num">{String(idx + 1).padStart(2, '0')}</span>
                <span className="name">{c}</span>
                <span className="count">{counts[c] ?? '–'} items</span>
                <span className="go"><ArrowUpRight size={20} /></span>
              </Link>
            </Reveal>
          ))}
          {cats.map((c) => (
            <div key={c} className={`cat-preview ${hover === c ? 'show' : ''}`} style={{ left: pos.x + 150, top: pos.y }}>
              <img src={unsplash(CATEGORY_PHOTOS[c] || '1441986300917-64674bd600d8', 520)} alt="" />
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}

/* ---------- Daily spotlight: rotates each day; coupon price comes from the backend ---------- */
function DailySpotlight() {
  const { add } = useCart();
  const left = useCountdownToMidnight();
  const [product, setProduct] = useState(null);
  const [quote, setQuote] = useState(null);

  useEffect(() => {
    api.products({ minPrice: 2000, inStock: true, size: 50 }).then((r) => {
      if (!r.content.length) return;
      const start = new Date(new Date().getFullYear(), 0, 0);
      const day = Math.floor((new Date() - start) / 86400000);
      const p = r.content[day % r.content.length];
      setProduct(p);
      api.validateCoupon('SAVE20', p.price).then(setQuote).catch(() => setQuote(null));
    }).catch(() => {});
  }, []);

  if (!product) return null;
  const pad = (n) => String(n).padStart(2, '0');

  return (
    <section className="section" style={{ paddingTop: 0 }}>
      <div className="container">
        <Reveal className="deal">
          <div className="deal-media"><Img src={product.imageUrl.replace('w=800', 'w=1100')} alt={product.name} /></div>
          <div className="deal-body">
            <div className="eyebrow">Today's spotlight</div>
            <h2>{product.name}</h2>
            <p>{product.description}</p>
            <div style={{ display: 'flex', alignItems: 'baseline', gap: 16, flexWrap: 'wrap' }}>
              <span className="price-big">{money(quote ? quote.finalAmount : product.price)}</span>
              {quote && <span style={{ textDecoration: 'line-through', color: '#9b968a', fontSize: '1.2rem' }}>{money(product.price)}</span>}
              {quote && <span className="chip chip-lime">with SAVE20 · save {money(quote.discount)}</span>}
            </div>
            <div>
              <p style={{ fontFamily: 'var(--mono)', fontSize: '.72rem', textTransform: 'uppercase', letterSpacing: '.12em', marginBottom: 8 }}>New spotlight in</p>
              <div className="countdown">
                <div><b>{pad(left.h)}</b><span>Hours</span></div>
                <div><b>{pad(left.m)}</b><span>Mins</span></div>
                <div><b>{pad(left.s)}</b><span>Secs</span></div>
              </div>
            </div>
            <div className="hero-cta">
              <button className="btn btn-lime btn-lg" onClick={() => add(product, 1)}>Add to cart <Plus size={18} /></button>
              <Link to={`/products/${product.id}`} className="btn btn-dark btn-lg arrow-move" style={{ borderColor: 'var(--paper)' }}>Details <ArrowRight size={18} /></Link>
            </div>
          </div>
        </Reveal>
      </div>
    </section>
  );
}
