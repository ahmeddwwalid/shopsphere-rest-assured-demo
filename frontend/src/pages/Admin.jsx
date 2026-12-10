import { useEffect, useState } from 'react';
import { BarChart3, Boxes, DollarSign, Pencil, Plus, ShoppingCart, Tag, Trash2, TriangleAlert, Users, X } from 'lucide-react';
import { api, formatDate, money } from '../api';
import { useToast } from '../context/ToastContext';
import { FieldError, Img, Loader, StatusChip } from '../components/ui';

const TABS = [
  ['overview', 'Overview', BarChart3],
  ['products', 'Products', Boxes],
  ['orders', 'Orders', ShoppingCart],
  ['coupons', 'Coupons', Tag],
];

export default function Admin() {
  const [tab, setTab] = useState('overview');
  return (
    <div className="container" style={{ paddingBottom: 56 }}>
      <div className="page-title">
        <h1>Admin dashboard</h1>
        <p>Manage products, orders and promotions.</p>
      </div>
      <div className="admin-tabs" role="tablist">
        {TABS.map(([key, label, Icon]) => (
          <button key={key} className={tab === key ? 'active' : ''} onClick={() => setTab(key)} role="tab"><Icon size={16} /> {label}</button>
        ))}
      </div>
      {tab === 'overview' && <Overview />}
      {tab === 'products' && <ProductsAdmin />}
      {tab === 'orders' && <OrdersAdmin />}
      {tab === 'coupons' && <CouponsAdmin />}
    </div>
  );
}

/* ---------------- Overview ---------------- */
function Overview() {
  const [stats, setStats] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => { api.stats().then(setStats).catch((e) => setError(e.message)); }, []);
  if (error) return <div className="alert alert-error">{error}</div>;
  if (!stats) return <Loader />;
  const max = Math.max(1, ...Object.values(stats.ordersByStatus));
  const colors = { PENDING: '#c27a00', CONFIRMED: '#4f46e5', SHIPPED: '#0b6bcb', DELIVERED: '#12a150', CANCELLED: '#e11d48' };

  return (
    <>
      <div className="stat-grid">
        <Stat icon={<DollarSign size={22} />} bg="var(--success-50)" fg="var(--success)" label="Revenue" value={money(stats.totalRevenue)} />
        <Stat icon={<ShoppingCart size={22} />} bg="var(--primary-50)" fg="var(--primary)" label="Orders" value={stats.totalOrders} />
        <Stat icon={<Boxes size={22} />} bg="#e6f4ff" fg="#0b6bcb" label="Products" value={stats.totalProducts} />
        <Stat icon={<Users size={22} />} bg="var(--accent-50)" fg="var(--accent)" label="Customers" value={stats.totalUsers} />
      </div>
      <div className="two-col" style={{ gridTemplateColumns: '1fr 1fr' }}>
        <div className="card card-pad">
          <h3>Orders by status</h3>
          <div className="status-bars">
            {Object.entries(stats.ordersByStatus).map(([s, n]) => (
              <div className="row" key={s}>
                <StatusChip status={s} />
                <div className="track"><div className="fill" style={{ width: `${(n / max) * 100}%`, background: colors[s] }} /></div>
                <span style={{ textAlign: 'right' }}>{n}</span>
              </div>
            ))}
          </div>
        </div>
        <div className="card card-pad">
          <h3>Inventory alerts</h3>
          <div style={{ display: 'flex', gap: 14, alignItems: 'center' }}>
            <span className="perk-icon" style={{ background: 'var(--warning-50)', color: 'var(--warning)' }}><TriangleAlert size={20} /></span>
            <div>
              <b style={{ fontSize: '1.6rem' }}>{stats.lowStockProducts}</b>
              <p className="muted">products have fewer than 5 units left (including sold-out items).</p>
            </div>
          </div>
        </div>
      </div>
    </>
  );
}

function Stat({ icon, bg, fg, label, value }) {
  return (
    <div className="stat">
      <span className="ic" style={{ background: bg, color: fg }}>{icon}</span>
      <div><small>{label}</small><b>{value}</b></div>
    </div>
  );
}

/* ---------------- Products ---------------- */
const EMPTY_PRODUCT = { name: '', description: '', price: '', stock: '', category: '', imageUrl: '', rating: '' };

function ProductsAdmin() {
  const toast = useToast();
  const [products, setProducts] = useState(null);
  const [editing, setEditing] = useState(null);

  const load = () => api.products({ size: 100 }).then((r) => setProducts(r.content)).catch((e) => toast.error(e.message));
  useEffect(() => { load(); }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const remove = async (p) => {
    if (!window.confirm(`Delete "${p.name}"? It will be removed from the catalog and all carts.`)) return;
    try { const r = await api.deleteProduct(p.id); toast.success(r.message); load(); } catch (e) { toast.error(e.message); }
  };

  if (!products) return <Loader />;
  return (
    <div className="card">
      <div className="card-head">
        <h3>Products ({products.length})</h3>
        <button className="btn btn-primary btn-sm" onClick={() => setEditing(EMPTY_PRODUCT)}><Plus size={16} /> Add product</button>
      </div>
      <div className="table-wrap">
        <table className="table">
          <thead><tr><th>Product</th><th>Category</th><th>Price</th><th>Stock</th><th>Rating</th><th /></tr></thead>
          <tbody>
            {products.map((p) => (
              <tr key={p.id}>
                <td><div className="prod"><Img src={p.imageUrl} alt="" />{p.name}</div></td>
                <td>{p.category}</td>
                <td><b>{money(p.price)}</b></td>
                <td>{p.stock === 0 ? <span className="chip chip-danger">0</span> : p.stock < 5 ? <span className="chip chip-warning">{p.stock}</span> : p.stock}</td>
                <td>{p.rating?.toFixed(1)}</td>
                <td>
                  <div className="actions">
                    <button className="icon-btn" onClick={() => setEditing(p)} aria-label={`Edit ${p.name}`}><Pencil size={15} /></button>
                    <button className="icon-btn" onClick={() => remove(p)} aria-label={`Delete ${p.name}`}><Trash2 size={15} /></button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {editing && <ProductModal product={editing} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); load(); }} />}
    </div>
  );
}

function ProductModal({ product, onClose, onSaved }) {
  const toast = useToast();
  const isNew = !product.id;
  const [form, setForm] = useState({
    ...EMPTY_PRODUCT, ...product,
    price: product.price ?? '', stock: product.stock ?? '', rating: product.rating ?? '',
  });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const save = async (e) => {
    e.preventDefault();
    setBusy(true); setErrors({}); setError('');
    const body = {
      name: form.name, description: form.description, category: form.category, imageUrl: form.imageUrl,
      price: form.price === '' ? null : Number(form.price),
      stock: form.stock === '' ? null : Number(form.stock),
      rating: form.rating === '' ? null : Number(form.rating),
    };
    try {
      if (isNew) await api.createProduct(body); else await api.updateProduct(product.id, body);
      toast.success(isNew ? 'Product created' : 'Product updated');
      onSaved();
    } catch (err) {
      setError(err.message); setErrors(err.fieldErrors);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title={isNew ? 'Add product' : `Edit ${product.name}`} onClose={onClose}>
      <form onSubmit={save} noValidate>
        <div className="modal-body">
          {error && <div className="alert alert-error">{error}</div>}
          <div className="form-grid">
            <Field className="full" label="Name" error={errors.name}><input className={`input ${errors.name ? 'invalid' : ''}`} value={form.name} onChange={set('name')} /></Field>
            <Field label="Price (EGP)" error={errors.price}><input type="number" step="0.01" className={`input ${errors.price ? 'invalid' : ''}`} value={form.price} onChange={set('price')} /></Field>
            <Field label="Stock" error={errors.stock}><input type="number" className={`input ${errors.stock ? 'invalid' : ''}`} value={form.stock} onChange={set('stock')} /></Field>
            <Field label="Category" error={errors.category}><input className={`input ${errors.category ? 'invalid' : ''}`} value={form.category} onChange={set('category')} placeholder="Electronics" /></Field>
            <Field label="Rating (0–5)" error={errors.rating}><input type="number" step="0.1" className={`input ${errors.rating ? 'invalid' : ''}`} value={form.rating} onChange={set('rating')} /></Field>
            <Field className="full" label="Image URL" error={errors.imageUrl}><input className="input" value={form.imageUrl || ''} onChange={set('imageUrl')} placeholder="https://images.unsplash.com/…" /></Field>
            <Field className="full" label="Description" error={errors.description}><textarea className="textarea" value={form.description || ''} onChange={set('description')} /></Field>
          </div>
        </div>
        <div className="modal-foot">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" disabled={busy}>{busy ? <span className="spinner" /> : isNew ? 'Create product' : 'Save changes'}</button>
        </div>
      </form>
    </Modal>
  );
}

/* ---------------- Orders ---------------- */
function OrdersAdmin() {
  const toast = useToast();
  const [orders, setOrders] = useState(null);
  const load = () => api.orders(true).then(setOrders).catch((e) => toast.error(e.message));
  useEffect(() => { load(); }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const move = async (o, status) => {
    if (!status) return;
    try { await api.updateOrderStatus(o.id, status); toast.success(`${o.orderNumber} → ${status}`); load(); } catch (e) { toast.error(e.message); }
  };

  if (!orders) return <Loader />;
  return (
    <div className="card">
      <div className="card-head"><h3>All orders ({orders.length})</h3></div>
      <div className="table-wrap">
        <table className="table">
          <thead><tr><th>Order</th><th>Customer</th><th>Date</th><th>Items</th><th>Total</th><th>Status</th><th>Change status</th></tr></thead>
          <tbody>
            {orders.map((o) => (
              <tr key={o.id}>
                <td><b>{o.orderNumber}</b></td>
                <td>{o.customerName}<div className="muted" style={{ fontSize: '.8rem' }}>{o.customerEmail}</div></td>
                <td>{formatDate(o.createdAt)}</td>
                <td>{o.items.reduce((s, i) => s + i.quantity, 0)}</td>
                <td><b>{money(o.total)}</b>{o.couponCode && <div className="muted" style={{ fontSize: '.8rem' }}>{o.couponCode}</div>}</td>
                <td><StatusChip status={o.status} /></td>
                <td>
                  {o.allowedNextStatuses.length === 0 ? <span className="muted">Final</span> : (
                    <select className="select" style={{ height: 36, width: 150 }} value="" onChange={(e) => move(o, e.target.value)}>
                      <option value="">Move to…</option>
                      {o.allowedNextStatuses.map((s) => <option key={s} value={s}>{s}</option>)}
                    </select>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

/* ---------------- Coupons ---------------- */
const EMPTY_COUPON = { code: '', description: '', discountType: 'PERCENTAGE', discountValue: '', minOrderAmount: '', maxDiscount: '', validFrom: '', expiresAt: '', usageLimit: '' };
const STATE_CHIP = { ACTIVE: 'chip-success', EXPIRED: 'chip-danger', SCHEDULED: 'chip-primary', USED_UP: 'chip-warning', INACTIVE: 'chip-gray' };

function CouponsAdmin() {
  const toast = useToast();
  const [coupons, setCoupons] = useState(null);
  const [creating, setCreating] = useState(false);
  const load = () => api.coupons().then(setCoupons).catch((e) => toast.error(e.message));
  useEffect(() => { load(); }, []); // eslint-disable-line react-hooks/exhaustive-deps

  if (!coupons) return <Loader />;
  return (
    <div className="card">
      <div className="card-head">
        <h3>Coupons ({coupons.length})</h3>
        <button className="btn btn-primary btn-sm" onClick={() => setCreating(true)}><Plus size={16} /> New coupon</button>
      </div>
      <div className="table-wrap">
        <table className="table">
          <thead><tr><th>Code</th><th>Discount</th><th>Min. order</th><th>Valid</th><th>Used</th><th>State</th></tr></thead>
          <tbody>
            {coupons.map((c) => (
              <tr key={c.id}>
                <td><b style={{ fontFamily: 'ui-monospace, Menlo, monospace' }}>{c.code}</b><div className="muted" style={{ fontSize: '.8rem' }}>{c.description}</div></td>
                <td>{c.discountType === 'PERCENTAGE' ? `${Number(c.discountValue)}%` : money(c.discountValue)}{c.maxDiscount && <div className="muted" style={{ fontSize: '.8rem' }}>max {money(c.maxDiscount)}</div>}</td>
                <td>{money(c.minOrderAmount)}</td>
                <td style={{ whiteSpace: 'nowrap' }}>{formatDate(c.validFrom)} – {formatDate(c.expiresAt)}</td>
                <td>{c.usedCount}{c.usageLimit ? ` / ${c.usageLimit}` : ''}</td>
                <td><span className={`chip ${STATE_CHIP[c.state]}`}>{c.state.replace('_', ' ')}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {creating && <CouponModal onClose={() => setCreating(false)} onSaved={() => { setCreating(false); load(); }} />}
    </div>
  );
}

function CouponModal({ onClose, onSaved }) {
  const toast = useToast();
  const [form, setForm] = useState(EMPTY_COUPON);
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });
  const num = (v) => (v === '' ? null : Number(v));

  const save = async (e) => {
    e.preventDefault();
    setBusy(true); setErrors({}); setError('');
    try {
      await api.createCoupon({
        code: form.code, description: form.description, discountType: form.discountType,
        discountValue: num(form.discountValue), minOrderAmount: num(form.minOrderAmount), maxDiscount: num(form.maxDiscount),
        validFrom: form.validFrom || null, expiresAt: form.expiresAt || null, usageLimit: num(form.usageLimit),
      });
      toast.success(`Coupon ${form.code.toUpperCase()} created`);
      onSaved();
    } catch (err) {
      setError(err.message); setErrors(err.fieldErrors);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title="New coupon" onClose={onClose}>
      <form onSubmit={save} noValidate>
        <div className="modal-body">
          {error && <div className="alert alert-error">{error}</div>}
          <div className="form-grid">
            <Field label="Code" error={errors.code}><input className={`input ${errors.code ? 'invalid' : ''}`} value={form.code} onChange={set('code')} placeholder="SPRING15" style={{ textTransform: 'uppercase' }} /></Field>
            <Field label="Type" error={errors.discountType}>
              <select className="select" value={form.discountType} onChange={set('discountType')}>
                <option value="PERCENTAGE">Percentage (%)</option>
                <option value="FIXED">Fixed amount (EGP)</option>
              </select>
            </Field>
            <Field label="Discount value" error={errors.discountValue}><input type="number" className={`input ${errors.discountValue ? 'invalid' : ''}`} value={form.discountValue} onChange={set('discountValue')} /></Field>
            <Field label="Minimum order (EGP)" error={errors.minOrderAmount}><input type="number" className="input" value={form.minOrderAmount} onChange={set('minOrderAmount')} placeholder="0" /></Field>
            <Field label="Max discount (EGP, optional)" error={errors.maxDiscount}><input type="number" className="input" value={form.maxDiscount} onChange={set('maxDiscount')} /></Field>
            <Field label="Usage limit (optional)" error={errors.usageLimit}><input type="number" className="input" value={form.usageLimit} onChange={set('usageLimit')} /></Field>
            <Field label="Valid from" error={errors.validFrom}><input type="date" className="input" value={form.validFrom} onChange={set('validFrom')} /></Field>
            <Field label="Expires on" error={errors.expiresAt}><input type="date" className={`input ${errors.expiresAt ? 'invalid' : ''}`} value={form.expiresAt} onChange={set('expiresAt')} /></Field>
            <Field className="full" label="Description" error={errors.description}><input className="input" value={form.description} onChange={set('description')} /></Field>
          </div>
        </div>
        <div className="modal-foot">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" disabled={busy}>{busy ? <span className="spinner" /> : 'Create coupon'}</button>
        </div>
      </form>
    </Modal>
  );
}

/* ---------------- Shared ---------------- */
function Modal({ title, onClose, children }) {
  return (
    <div className="modal-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className="modal" role="dialog" aria-label={title}>
        <div className="modal-head"><h3>{title}</h3><button className="icon-btn" onClick={onClose} aria-label="Close"><X size={16} /></button></div>
        {children}
      </div>
    </div>
  );
}

function Field({ label, error, className = '', children }) {
  return (
    <div className={`field ${className}`}>
      <label>{label}</label>
      {children}
      <FieldError msg={error} />
    </div>
  );
}
