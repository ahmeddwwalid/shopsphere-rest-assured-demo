import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { CheckCircle2, PackageX } from 'lucide-react';
import { api, formatDate, money } from '../api';
import { Empty, Img, Loader, StatusChip } from '../components/ui';

const COLORS = ['#c8f031', '#e2562f', '#9fd0ff', '#d9c8ff', '#fbe9a6'];

function Confetti() {
  const [pieces] = useState(() => Array.from({ length: 60 }, (_, i) => ({
    left: Math.random() * 100, delay: Math.random() * 0.8, dur: 2.4 + Math.random() * 1.8,
    color: COLORS[i % COLORS.length], round: i % 3 === 0,
  })));
  const [done, setDone] = useState(false);
  useEffect(() => { const t = setTimeout(() => setDone(true), 5000); return () => clearTimeout(t); }, []);
  if (done) return null;
  return (
    <div className="confetti" aria-hidden="true">
      {pieces.map((p, i) => (
        <i key={i} style={{ left: `${p.left}%`, background: p.color, borderRadius: p.round ? '50%' : 2,
          animationDuration: `${p.dur}s`, animationDelay: `${p.delay}s` }} />
      ))}
    </div>
  );
}

export default function OrderConfirmation() {
  const { id } = useParams();
  const [order, setOrder] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => { api.order(id).then(setOrder).catch((e) => setError(e.message)); }, [id]);

  if (error) return <div className="container section"><Empty icon={<PackageX size={32} />} title="Order not found" text={error} /></div>;
  if (!order) return <Loader />;

  return (
    <div className="container">
      <Confetti />
      <div className="confirm">
        <div className="confirm-icon"><CheckCircle2 size={44} /></div>
        <h1>It's <em>yours.</em> Thank you!</h1>
        <p className="muted" style={{ marginTop: 8 }}>We've received your order and will start preparing it right away.</p>
        <span className="order-no" data-testid="order-number">{order.orderNumber}</span>

        <div className="card card-pad">
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16, flexWrap: 'wrap', gap: 8 }}>
            <h3 style={{ margin: 0 }}>Order details</h3>
            <StatusChip status={order.status} />
          </div>
          <div className="mini-items" style={{ maxHeight: 'none' }}>
            {order.items.map((i) => (
              <div className="mini-item" key={i.productId}>
                <Img src={i.imageUrl} alt={i.productName} />
                <div className="grow">{i.productName}<div className="q">{i.quantity} × {money(i.unitPrice)}</div></div>
                <b>{money(i.lineTotal)}</b>
              </div>
            ))}
          </div>
          <div className="summary-row"><span>Subtotal</span><span>{money(order.subtotal)}</span></div>
          {Number(order.discount) > 0 && (
            <div className="summary-row"><span>Discount ({order.couponCode})</span><span className="discount">−{money(order.discount)}</span></div>
          )}
          <div className="summary-row"><span>Shipping</span><span>{Number(order.shippingFee) === 0 ? 'Free' : money(order.shippingFee)}</span></div>
          <div className="summary-row total"><span>Total paid</span><span data-testid="order-total">{money(order.total)}</span></div>
          <div className="summary-row" style={{ marginTop: 12 }}><span>Ship to</span><span style={{ textAlign: 'right' }}>{order.shippingAddress}</span></div>
          <div className="summary-row"><span>Payment</span><span>{order.paymentMethod === 'CARD' ? 'Card' : 'Cash on delivery'}</span></div>
          <div className="summary-row"><span>Date</span><span>{formatDate(order.createdAt)}</span></div>
        </div>

        <div style={{ display: 'flex', gap: 12, justifyContent: 'center', marginTop: 24, flexWrap: 'wrap' }}>
          <Link to="/orders" className="btn btn-primary">View my orders</Link>
          <Link to="/products" className="btn btn-ghost">Continue shopping</Link>
        </div>
      </div>
    </div>
  );
}
