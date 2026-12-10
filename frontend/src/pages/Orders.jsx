import { Fragment, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ChevronDown, ChevronUp, Package } from 'lucide-react';
import { api, formatDate, money } from '../api';
import { useToast } from '../context/ToastContext';
import { Empty, Img, Loader, StatusChip } from '../components/ui';

const FLOW = ['PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED'];

function Timeline({ status }) {
  if (status === 'CANCELLED') return <span className="chip status-CANCELLED">Order cancelled</span>;
  const idx = FLOW.indexOf(status);
  return (
    <div className="timeline">
      {FLOW.map((s, i) => (
        <Fragment key={s}>
          {i > 0 && <span className={`bar ${i <= idx ? 'done' : ''}`} />}
          <span className={`step ${i <= idx ? 'done' : ''}`}><span className="d" />{s.charAt(0) + s.slice(1).toLowerCase()}</span>
        </Fragment>
      ))}
    </div>
  );
}

export default function Orders() {
  const toast = useToast();
  const [orders, setOrders] = useState(null);
  const [error, setError] = useState('');
  const [open, setOpen] = useState({});

  const load = () => api.orders().then(setOrders).catch((e) => { setError(e.message); setOrders([]); });
  useEffect(() => { load(); }, []);

  const cancel = async (order) => {
    if (!window.confirm(`Cancel order ${order.orderNumber}?`)) return;
    try {
      await api.cancelOrder(order.id);
      toast.success(`Order ${order.orderNumber} cancelled`);
      load();
    } catch (e) {
      toast.error(e.message);
    }
  };

  if (!orders) return <Loader />;

  return (
    <div className="container" style={{ paddingBottom: 56 }}>
      <div className="page-title">
        <h1>My orders</h1>
        <p>Track, review and manage your purchases.</p>
      </div>
      <div style={{ marginTop: 24 }}>
        {error && <div className="alert alert-error">{error}</div>}
        {orders.length === 0 ? (
          <Empty icon={<Package size={32} />} title="No orders yet" text="When you place an order it will show up here."
            action={<Link to="/products" className="btn btn-primary">Start shopping</Link>} />
        ) : orders.map((o) => (
          <div className="card order-card" key={o.id} data-testid="order-card">
            <div className="order-head">
              <div className="meta">
                <div><small>Order</small><b>{o.orderNumber}</b></div>
                <div><small>Placed</small><b>{formatDate(o.createdAt)}</b></div>
                <div><small>Total</small><b>{money(o.total)}</b></div>
                <div><small>Items</small><b>{o.items.reduce((s, i) => s + i.quantity, 0)}</b></div>
              </div>
              <StatusChip status={o.status} />
            </div>
            <div className="order-body">
              <div>
                <div className="thumbs">{o.items.map((i) => <Img key={i.productId} src={i.imageUrl} alt={i.productName} title={i.productName} />)}</div>
                <div style={{ marginTop: 12 }}><Timeline status={o.status} /></div>
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <button className="btn btn-ghost btn-sm" onClick={() => setOpen({ ...open, [o.id]: !open[o.id] })}>
                  {open[o.id] ? <>Hide details <ChevronUp size={15} /></> : <>View details <ChevronDown size={15} /></>}
                </button>
                {o.allowedNextStatuses.includes('CANCELLED') && (
                  <button className="btn btn-danger btn-sm" onClick={() => cancel(o)}>Cancel order</button>
                )}
              </div>
            </div>
            {open[o.id] && (
              <div className="order-items-list">
                {o.items.map((i) => (
                  <div className="row" key={i.productId}><span>{i.productName} × {i.quantity}</span><b>{money(i.lineTotal)}</b></div>
                ))}
                <div className="row"><span>Subtotal</span><span>{money(o.subtotal)}</span></div>
                {Number(o.discount) > 0 && <div className="row"><span>Discount ({o.couponCode})</span><span style={{ color: 'var(--success)' }}>−{money(o.discount)}</span></div>}
                <div className="row"><span>Shipping</span><span>{Number(o.shippingFee) === 0 ? 'Free' : money(o.shippingFee)}</span></div>
                <div className="row"><span>Ship to</span><span>{o.shippingAddress}</span></div>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
