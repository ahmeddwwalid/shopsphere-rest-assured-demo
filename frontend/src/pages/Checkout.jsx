import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { AlertCircle, Banknote, CreditCard, Lock, Tag, X } from 'lucide-react';
import { api, money, useStore } from '../api';
import { useCart } from '../context/CartContext';
import { useToast } from '../context/ToastContext';
import { FieldError, Img } from '../components/ui';

export default function Checkout() {
  const { cart, refresh } = useCart();
  const store = useStore();
  const toast = useToast();
  const navigate = useNavigate();
  const [address, setAddress] = useState({ street: '', city: '', country: 'Egypt' });
  const [payment, setPayment] = useState('CARD');
  const [code, setCode] = useState('');
  const [coupon, setCoupon] = useState(null);
  const [couponError, setCouponError] = useState('');
  const [checking, setChecking] = useState(false);
  const [placing, setPlacing] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  if (cart.items.length === 0 && !placing) return <Navigate to="/cart" replace />;

  const applyCoupon = async (e) => {
    e.preventDefault();
    if (!code.trim()) return;
    setChecking(true); setCouponError('');
    try {
      const res = await api.validateCoupon(code.trim(), cart.subtotal);
      setCoupon(res);
      toast.success(`Coupon ${res.code} applied: you save ${money(res.discount)}`);
    } catch (err) {
      setCoupon(null);
      setCouponError(err.fieldErrors?.code || err.message);
    } finally {
      setChecking(false);
    }
  };

  const placeOrder = async (e) => {
    e.preventDefault();
    setPlacing(true); setError(''); setFieldErrors({});
    const shippingAddress = [address.street, address.city, address.country].map((s) => s.trim()).filter(Boolean).join(', ');
    try {
      const order = await api.placeOrder({ shippingAddress, paymentMethod: payment, couponCode: coupon?.code || null });
      await refresh();
      navigate(`/order-confirmation/${order.id}`, { replace: true });
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors);
      setPlacing(false);
    }
  };

  // Display-only estimate; the backend calculates the real total when the order is placed.
  const discount = coupon ? Number(coupon.discount) : 0;
  const afterDiscount = Number(cart.subtotal) - discount;
  const shipping = afterDiscount >= store.freeShippingThreshold ? 0 : Number(store.shippingFee);

  return (
    <div className="container">
      <div className="page-title">
        <h1>Checkout</h1>
        <p>Almost there! Confirm your details to place the order.</p>
      </div>

      <form className="two-col" style={{ marginTop: 24 }} onSubmit={placeOrder} noValidate>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          {error && <div className="alert alert-error" data-testid="checkout-error"><AlertCircle size={18} /> {error}</div>}

          <section className="card card-pad">
            <h3><span className="step-num">1</span> Shipping address</h3>
            <div className="form-grid">
              <div className="field full">
                <label htmlFor="street">Street address</label>
                <input id="street" className={`input ${fieldErrors.shippingAddress ? 'invalid' : ''}`} placeholder="12 Tahrir Street, Apartment 4"
                  value={address.street} onChange={(e) => setAddress({ ...address, street: e.target.value })} />
              </div>
              <div className="field">
                <label htmlFor="city">City</label>
                <input id="city" className="input" placeholder="Cairo" value={address.city}
                  onChange={(e) => setAddress({ ...address, city: e.target.value })} />
              </div>
              <div className="field">
                <label htmlFor="country">Country</label>
                <input id="country" className="input" value={address.country}
                  onChange={(e) => setAddress({ ...address, country: e.target.value })} />
              </div>
            </div>
            <FieldError msg={fieldErrors.shippingAddress} />
          </section>

          <section className="card card-pad">
            <h3><span className="step-num">2</span> Payment method</h3>
            <div className="pay-options">
              <label className={`pay-option ${payment === 'CARD' ? 'selected' : ''}`}>
                <input type="radio" name="payment" checked={payment === 'CARD'} onChange={() => setPayment('CARD')} />
                <CreditCard size={22} />
                <div><b>Card</b><small>Pay securely on delivery confirmation</small></div>
              </label>
              <label className={`pay-option ${payment === 'CASH_ON_DELIVERY' ? 'selected' : ''}`}>
                <input type="radio" name="payment" checked={payment === 'CASH_ON_DELIVERY'} onChange={() => setPayment('CASH_ON_DELIVERY')} />
                <Banknote size={22} />
                <div><b>Cash on delivery</b><small>Pay when your order arrives</small></div>
              </label>
            </div>
            <p className="hint" style={{ marginTop: 12 }}>Demo store: no real payment is taken and no card details are collected.</p>
          </section>
        </div>

        <aside className="card card-pad summary">
          <h3>Your order</h3>
          <div className="mini-items">
            {cart.items.map((i) => (
              <div className="mini-item" key={i.id}>
                <Img src={i.imageUrl} alt={i.productName} />
                <div className="grow">{i.productName}<div className="q">Qty {i.quantity}</div></div>
                <b>{money(i.lineTotal)}</b>
              </div>
            ))}
          </div>

          {coupon ? (
            <div className="applied-coupon" data-testid="applied-coupon">
              <span><Tag size={14} /> {coupon.code} applied</span>
              <button type="button" onClick={() => { setCoupon(null); setCode(''); }} aria-label="Remove coupon"><X size={16} /></button>
            </div>
          ) : (
            <>
              <div className="coupon-row">
                <input className={`input ${couponError ? 'invalid' : ''}`} placeholder="Coupon code" value={code}
                  onChange={(e) => setCode(e.target.value)} aria-label="Coupon code" data-testid="coupon-input" />
                <button type="button" className="btn btn-dark" onClick={applyCoupon} disabled={checking || !code.trim()}>
                  {checking ? <span className="spinner" /> : 'Apply'}
                </button>
              </div>
              <FieldError msg={couponError} />
              <p className="hint" style={{ marginTop: 6 }}>Try WELCOME10, SAVE20 or FLAT250</p>
            </>
          )}

          <div style={{ marginTop: 16 }}>
            <div className="summary-row"><span>Subtotal</span><span>{money(cart.subtotal)}</span></div>
            {coupon && <div className="summary-row"><span>Discount</span><span className="discount">−{money(discount)}</span></div>}
            <div className="summary-row"><span>Shipping</span><span>{shipping === 0 ? 'Free' : money(shipping)}</span></div>
            <div className="summary-row total"><span>Total</span><span data-testid="checkout-total">{money(afterDiscount + shipping)}</span></div>
          </div>

          <button className="btn btn-primary btn-lg btn-block" style={{ marginTop: 16 }} disabled={placing} data-testid="place-order">
            {placing ? <span className="spinner" /> : <><Lock size={16} /> Place order</>}
          </button>
          <Link to="/cart" className="btn btn-ghost btn-block" style={{ marginTop: 10 }}>Back to cart</Link>
        </aside>
      </form>
    </div>
  );
}
