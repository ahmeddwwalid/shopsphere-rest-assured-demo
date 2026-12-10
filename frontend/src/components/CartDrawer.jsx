import { Link } from 'react-router-dom';
import { ArrowRight, ShoppingBag, Trash2, Truck, X } from 'lucide-react';
import { money, useStore } from '../api';
import { useCart } from '../context/CartContext';
import { Img, QtyStepper } from './ui';

/** Slide-out mini cart that opens whenever something is added. All data comes from GET/PUT/DELETE /api/cart. */
export default function CartDrawer() {
  const { cart, drawerOpen, setDrawerOpen, update, remove } = useCart();
  const close = () => setDrawerOpen(false);
  const { freeShippingThreshold } = useStore();
  const subtotal = Number(cart.subtotal);
  const remaining = Math.max(0, freeShippingThreshold - subtotal);

  return (
    <>
      <div className={`drawer-backdrop ${drawerOpen ? 'open' : ''}`} onClick={close} />
      <aside className={`drawer ${drawerOpen ? 'open' : ''}`} aria-hidden={!drawerOpen} aria-label="Shopping cart">
        <div className="drawer-head">
          <h3><ShoppingBag size={20} /> Your cart <span className="chip chip-primary">{cart.totalItems}</span></h3>
          <button className="icon-btn" onClick={close} aria-label="Close cart"><X size={18} /></button>
        </div>

        {cart.items.length === 0 ? (
          <div className="drawer-empty">
            <div className="empty-ic"><ShoppingBag size={30} /></div>
            <b>Your cart is empty</b>
            <p className="muted">Discover something you'll love.</p>
            <Link to="/products" className="btn btn-primary" onClick={close}>Browse products</Link>
          </div>
        ) : (
          <>
            <div className="free-ship" style={{ margin: '16px 20px 0' }}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <Truck size={16} />
                {remaining > 0 ? <span>Add <b>{money(remaining)}</b> for free shipping</span> : <span>Free shipping unlocked! 🎉</span>}
              </div>
              <div className="progress"><div style={{ width: `${Math.min(100, (subtotal / freeShippingThreshold) * 100)}%` }} /></div>
            </div>
            <div className="drawer-items">
              {cart.items.map((i) => (
                <div className="drawer-item" key={i.id}>
                  <Img src={i.imageUrl} alt={i.productName} />
                  <div className="grow">
                    <Link to={`/products/${i.productId}`} onClick={close} className="name">{i.productName}</Link>
                    <span className="muted">{money(i.unitPrice)}</span>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 8 }}>
                      <QtyStepper small value={i.quantity} max={Math.min(10, i.availableStock)} onChange={(q) => update(i.id, q)} />
                      <button className="icon-btn" style={{ width: 34, height: 34 }} onClick={() => remove(i.id)} aria-label={`Remove ${i.productName}`}><Trash2 size={15} /></button>
                    </div>
                  </div>
                  <b>{money(i.lineTotal)}</b>
                </div>
              ))}
            </div>
            <div className="drawer-foot">
              <div className="summary-row total" style={{ borderTop: 0, marginTop: 0, paddingTop: 0 }}><span>Subtotal</span><span>{money(cart.subtotal)}</span></div>
              <Link to="/checkout" className="btn btn-primary btn-lg btn-block" onClick={close}>Checkout <ArrowRight size={18} /></Link>
              <Link to="/cart" className="btn btn-ghost btn-block" onClick={close} style={{ marginTop: 8 }}>View full cart</Link>
            </div>
          </>
        )}
      </aside>
    </>
  );
}
