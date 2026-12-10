import { Link } from 'react-router-dom';
import { ArrowRight, ShoppingBag, Trash2, Truck } from 'lucide-react';
import { money, useStore } from '../api';
import { useCart } from '../context/CartContext';
import { Empty, Img, Loader, QtyStepper } from '../components/ui';

export default function Cart() {
  const { cart, loading, update, remove } = useCart();
  const { freeShippingThreshold: FREE_SHIPPING } = useStore();

  if (loading && cart.items.length === 0) return <Loader />;

  if (cart.items.length === 0) {
    return (
      <div className="container section">
        <Empty icon={<ShoppingBag size={32} />} title="Your cart is empty"
          text="Looks like you haven't added anything yet. Let's fix that."
          action={<Link to="/products" className="btn btn-primary">Start shopping <ArrowRight size={16} /></Link>} />
      </div>
    );
  }

  const subtotal = Number(cart.subtotal);
  const remaining = Math.max(0, FREE_SHIPPING - subtotal);

  return (
    <div className="container">
      <div className="page-title">
        <h1>Shopping cart</h1>
        <p>{cart.totalItems} item{cart.totalItems === 1 ? '' : 's'} in your cart</p>
      </div>

      <div className="two-col" style={{ marginTop: 24 }}>
        <div className="card">
          {cart.items.map((item) => (
            <div className="cart-item" key={item.id} data-testid="cart-item">
              <Link to={`/products/${item.productId}`}><Img src={item.imageUrl} alt={item.productName} /></Link>
              <div>
                <Link to={`/products/${item.productId}`} className="name">{item.productName}</Link>
                <div className="unit">{money(item.unitPrice)} each</div>
                {item.availableStock < 5 && <div className="unit" style={{ color: 'var(--warning)', fontWeight: 700 }}>Only {item.availableStock} left</div>}
              </div>
              <div className="right">
                <span className="line-total">{money(item.lineTotal)}</span>
                <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                  <QtyStepper small value={item.quantity} max={Math.min(10, item.availableStock)} onChange={(q) => update(item.id, q)} />
                  <button className="icon-btn" onClick={() => remove(item.id)} aria-label={`Remove ${item.productName}`}><Trash2 size={16} /></button>
                </div>
              </div>
            </div>
          ))}
        </div>

        <aside className="card card-pad summary">
          <h3>Order summary</h3>
          <div className="free-ship">
            <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
              <Truck size={16} />
              {remaining > 0 ? <span>Add <b>{money(remaining)}</b> more for free shipping</span> : <span>You've unlocked <b>free shipping!</b></span>}
            </div>
            <div className="progress"><div style={{ width: `${Math.min(100, (subtotal / FREE_SHIPPING) * 100)}%` }} /></div>
          </div>
          <div className="summary-row"><span>Subtotal</span><span data-testid="cart-subtotal">{money(cart.subtotal)}</span></div>
          <div className="summary-row"><span>Shipping</span><span>Calculated at checkout</span></div>
          <div className="summary-row total"><span>Total</span><span>{money(cart.subtotal)}</span></div>
          <Link to="/checkout" className="btn btn-primary btn-lg btn-block" style={{ marginTop: 16 }}>
            Proceed to checkout <ArrowRight size={18} />
          </Link>
          <Link to="/products" className="btn btn-ghost btn-block" style={{ marginTop: 10 }}>Continue shopping</Link>
        </aside>
      </div>
    </div>
  );
}
