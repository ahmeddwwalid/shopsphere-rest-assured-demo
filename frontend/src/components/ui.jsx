import { Link, Navigate, useLocation } from 'react-router-dom';
import { Minus, Plus, ShoppingBag, Star } from 'lucide-react';
import { FALLBACK_IMG, money } from '../api';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

export function Img({ src, alt, ...rest }) {
  return <img src={src || FALLBACK_IMG} alt={alt} loading="lazy" onError={(e) => { e.currentTarget.src = FALLBACK_IMG; }} {...rest} />;
}

export function Stars({ value = 0, showValue = true }) {
  return (
    <span className="stars" aria-label={`Rated ${value} out of 5`}>
      {[1, 2, 3, 4, 5].map((i) => (
        <Star key={i} size={14} fill={value >= i - 0.25 ? 'currentColor' : 'none'} strokeWidth={value >= i - 0.25 ? 0 : 2} />
      ))}
      {showValue && <small>{Number(value).toFixed(1)}</small>}
    </span>
  );
}

export function StockChip({ stock }) {
  if (stock === 0) return <span className="chip chip-danger">Out of stock</span>;
  if (stock < 5) return <span className="chip chip-warning">Only {stock} left</span>;
  return null;
}

const TINTS = ['var(--peach)', 'var(--lilac)', 'var(--mint)', 'var(--sky)', 'var(--butter)'];

export function ProductCard({ product, index }) {
  const { add } = useCart();
  return (
    <article className="product-card" data-testid="product-card">
      <Link to={`/products/${product.id}`} className="product-media" style={{ '--tint': TINTS[product.id % TINTS.length] }}>
        <Img src={product.imageUrl} alt={product.name} />
        {index && <span className="idx">№{String(index).padStart(2, '0')}</span>}
        <div className="tags">
          {product.rating >= 4.7 && <span className="chip chip-lime">Bestseller</span>}
          {product.stock === 0 && <span className="chip chip-danger">Sold out</span>}
          {product.stock > 0 && product.stock < 5 && <span className="chip chip-accent">Only {product.stock} left</span>}
        </div>
        <div className="quick-add" onClick={(e) => e.preventDefault()}>
          <button className="btn btn-lime btn-block btn-sm" disabled={product.stock === 0} onClick={() => add(product, 1)}>
            <ShoppingBag size={15} /> {product.stock === 0 ? 'Sold out' : 'Quick add'}
          </button>
        </div>
      </Link>
      <div className="product-body">
        <span className="product-cat">{product.category}</span>
        <Link to={`/products/${product.id}`} className="product-name">{product.name}</Link>
        <Stars value={product.rating} />
        <div className="product-foot">
          <span className="price">{money(product.price)}</span>
          <button className="icon-btn" aria-label={`Add ${product.name} to cart`} disabled={product.stock === 0}
            onClick={() => add(product, 1)} title="Add to cart">
            <Plus size={18} />
          </button>
        </div>
      </div>
    </article>
  );
}

export function ProductSkeleton() {
  return (
    <div className="product-card">
      <div className="skeleton" style={{ aspectRatio: '1 / 1', borderRadius: 0 }} />
      <div className="product-body">
        <div className="skeleton" style={{ height: 12, width: '40%' }} />
        <div className="skeleton" style={{ height: 18, width: '85%' }} />
        <div className="skeleton" style={{ height: 22, width: '35%', marginTop: 12 }} />
      </div>
    </div>
  );
}

export function QtyStepper({ value, min = 1, max = 10, onChange, small }) {
  return (
    <div className={`qty ${small ? 'sm' : ''}`}>
      <button type="button" onClick={() => onChange(value - 1)} disabled={value <= min} aria-label="Decrease quantity"><Minus size={16} /></button>
      <span data-testid="qty-value">{value}</span>
      <button type="button" onClick={() => onChange(value + 1)} disabled={value >= max} aria-label="Increase quantity"><Plus size={16} /></button>
    </div>
  );
}

export function Empty({ icon, title, text, action }) {
  return (
    <div className="empty">
      <div className="ic">{icon}</div>
      <h3>{title}</h3>
      <p>{text}</p>
      {action}
    </div>
  );
}

export function Loader() {
  return <div className="center"><div className="spinner dark" /></div>;
}

export function StatusChip({ status }) {
  return <span className={`chip status-${status}`}>{status.charAt(0) + status.slice(1).toLowerCase()}</span>;
}

export function RequireAuth({ children, admin = false }) {
  const { user, ready, isAdmin } = useAuth();
  const location = useLocation();
  if (!ready) return <Loader />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (admin && !isAdmin) return <Navigate to="/" replace />;
  return children;
}

export function FieldError({ msg }) {
  return msg ? <span className="field-error">{msg}</span> : null;
}
