import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ChevronRight, PackageX, RotateCcw, ShieldCheck, ShoppingBag, Truck, Zap } from 'lucide-react';
import { api, money } from '../api';
import { useCart } from '../context/CartContext';
import { Empty, Img, Loader, ProductCard, QtyStepper, Stars } from '../components/ui';

export default function ProductDetails() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { add } = useCart();
  const [product, setProduct] = useState(null);
  const [related, setRelated] = useState([]);
  const [error, setError] = useState('');
  const [qty, setQty] = useState(1);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    setProduct(null); setError(''); setQty(1);
    api.product(id).then((p) => {
      setProduct(p);
      api.products({ category: p.category, size: 5 })
        .then((r) => setRelated(r.content.filter((x) => x.id !== p.id).slice(0, 4))).catch(() => {});
    }).catch((e) => setError(e.message));
  }, [id]);

  if (error) {
    return (
      <div className="container section">
        <Empty icon={<PackageX size={32} />} title="Product not found" text={error}
          action={<Link to="/products" className="btn btn-primary">Back to shop</Link>} />
      </div>
    );
  }
  if (!product) return <Loader />;

  const maxQty = Math.min(10, product.stock);
  const handleAdd = async (buyNow) => {
    setBusy(true);
    const ok = await add(product, qty, !buyNow);
    setBusy(false);
    if (ok && buyNow) navigate('/cart');
  };

  return (
    <div className="container">
      <nav className="breadcrumb">
        <Link to="/">Home</Link><ChevronRight size={14} />
        <Link to="/products">Shop</Link><ChevronRight size={14} />
        <Link to={`/products?category=${encodeURIComponent(product.category)}`}>{product.category}</Link><ChevronRight size={14} />
        <span style={{ color: 'var(--ink)' }}>{product.name}</span>
      </nav>

      <div className="pd">
        <div className="pd-media" onMouseMove={(e) => {
          const r = e.currentTarget.getBoundingClientRect();
          e.currentTarget.querySelector('img').style.transformOrigin =
            `${((e.clientX - r.left) / r.width) * 100}% ${((e.clientY - r.top) / r.height) * 100}%`;
        }}>
          <Img src={product.imageUrl?.replace('w=800', 'w=1400')} alt={product.name} />
          <span className="chip zoom-hint">Hover to zoom</span>
        </div>
        <div className="pd-info">
          <span className="chip chip-primary">{product.category}</span>
          <h1 data-testid="product-name">{product.name}</h1>
          <Stars value={product.rating} />
          <div className="pd-price" data-testid="product-price">{money(product.price)}</div>
          <p className="pd-desc">{product.description}</p>

          <div className="stock-line" data-testid="stock-status">
            {product.stock === 0 ? (
              <><span className="dot" style={{ background: 'var(--danger)' }} /> <span style={{ color: 'var(--danger)' }}>Out of stock</span></>
            ) : product.stock < 5 ? (
              <><span className="dot" style={{ background: 'var(--warning)' }} /> <span style={{ color: 'var(--warning)' }}>Hurry, only {product.stock} left in stock</span></>
            ) : (
              <><span className="dot" style={{ background: 'var(--success)' }} /> <span style={{ color: 'var(--success)' }}>In stock · {product.stock} available</span></>
            )}
          </div>

          {product.stock > 0 && (
            <div className="pd-actions">
              <QtyStepper value={qty} max={maxQty} onChange={setQty} />
              <button className="btn btn-primary btn-lg" onClick={() => handleAdd(false)} disabled={busy} data-testid="add-to-cart">
                <ShoppingBag size={18} /> Add to cart
              </button>
              <button className="btn btn-dark btn-lg" onClick={() => handleAdd(true)} disabled={busy}>
                <Zap size={18} /> Buy now
              </button>
            </div>
          )}
          {product.stock > 0 && <p className="hint" style={{ marginTop: 10 }}>Maximum 10 units per item per order.</p>}

          <div className="pd-perks">
            <div><Truck size={18} /> Free shipping over EGP 2,500</div>
            <div><RotateCcw size={18} /> 30-day free returns</div>
            <div><ShieldCheck size={18} /> 2-year warranty</div>
            <div><Zap size={18} /> Ships within 24 hours</div>
          </div>
        </div>
      </div>

      {related.length > 0 && (
        <section style={{ paddingBottom: 56 }}>
          <div className="section-head"><div><div className="eyebrow">You may also like</div><h2>More in {product.category}</h2></div></div>
          <div className="product-grid">{related.map((p) => <ProductCard key={p.id} product={p} />)}</div>
        </section>
      )}
    </div>
  );
}
