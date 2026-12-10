import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowRight, Eye, EyeOff, Lock, Mail } from 'lucide-react';
import { unsplash } from '../api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { FieldError } from '../components/ui';

const DEMO = [
  ['Customer', 'john@shop.com', 'John@1234'],
  ['Customer 2', 'sara@shop.com', 'Sara@1234'],
  ['Admin', 'admin@shop.com', 'Admin@123'],
];

export default function Login() {
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [show, setShow] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true); setError(''); setFieldErrors({});
    try {
      const user = await login(form.email, form.password);
      toast.success(`Welcome back, ${user.fullName.split(' ')[0]}!`);
      navigate(location.state?.from || (user.role === 'ADMIN' ? '/admin' : '/'), { replace: true });
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth">
      <div className="auth-visual">
        <img src={unsplash('1441986300917-64674bd600d8', 1400)} alt="Clothing store" />
        <div>
          <h2>Good to see you <em>again.</em></h2>
          <p>Sign in to track orders, save your cart across devices and unlock member-only coupon codes.</p>
        </div>
      </div>
      <div className="auth-form-wrap">
        <form className="auth-card" onSubmit={submit} noValidate>
          <h1>Sign in</h1>
          <p>New to ShopSphere? <Link to="/register">Create an account</Link></p>

          {error && <div className="alert alert-error" data-testid="login-error"><AlertCircle size={18} /> {error}</div>}

          <div className="field">
            <label htmlFor="email">Email</label>
            <div className="input-icon">
              <Mail size={17} />
              <input id="email" type="email" className={`input ${fieldErrors.email ? 'invalid' : ''}`} placeholder="you@example.com"
                value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} autoComplete="email" />
            </div>
            <FieldError msg={fieldErrors.email} />
          </div>
          <div className="field">
            <label htmlFor="password">Password</label>
            <div className="input-icon">
              <Lock size={17} />
              <input id="password" type={show ? 'text' : 'password'} className={`input ${fieldErrors.password ? 'invalid' : ''}`}
                placeholder="Your password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })}
                autoComplete="current-password" />
              <button type="button" className="toggle" onClick={() => setShow((s) => !s)} aria-label="Show password">
                {show ? <EyeOff size={17} /> : <Eye size={17} />}
              </button>
            </div>
            <FieldError msg={fieldErrors.password} />
          </div>
          <button className="btn btn-primary btn-lg btn-block" disabled={busy} data-testid="login-submit">
            {busy ? <span className="spinner" /> : <>Sign in <ArrowRight size={18} /></>}
          </button>

          <div className="demo-accounts">
            <b>Demo accounts (click to fill)</b>
            {DEMO.map(([label, email, password]) => (
              <button type="button" key={email} onClick={() => setForm({ email, password })}>{label}: {email}</button>
            ))}
          </div>
        </form>
      </div>
    </div>
  );
}
