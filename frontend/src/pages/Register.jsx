import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowRight, Eye, EyeOff, Lock, Mail, User } from 'lucide-react';
import { unsplash } from '../api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { FieldError } from '../components/ui';

export default function Register() {
  const { register } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [show, setShow] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [busy, setBusy] = useState(false);

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true); setError(''); setFieldErrors({});
    try {
      const user = await register(form);
      toast.success(`Account created. Welcome, ${user.fullName.split(' ')[0]}!`);
      navigate('/products');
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
        <img src={unsplash('1556228453-efd6c1ff04f6', 1400)} alt="Modern living room" />
        <div>
          <h2>Join the <em>sphere.</em></h2>
          <p>Create an account in seconds and get 10% off your first order with code WELCOME10.</p>
        </div>
      </div>
      <div className="auth-form-wrap">
        <form className="auth-card" onSubmit={submit} noValidate>
          <h1>Create account</h1>
          <p>Already have one? <Link to="/login">Sign in</Link></p>

          {error && <div className="alert alert-error" data-testid="register-error"><AlertCircle size={18} /> {error}</div>}

          <div className="field">
            <label htmlFor="fullName">Full name</label>
            <div className="input-icon">
              <User size={17} />
              <input id="fullName" className={`input ${fieldErrors.fullName ? 'invalid' : ''}`} placeholder="Mona Ali"
                value={form.fullName} onChange={set('fullName')} autoComplete="name" />
            </div>
            <FieldError msg={fieldErrors.fullName} />
          </div>
          <div className="field">
            <label htmlFor="email">Email</label>
            <div className="input-icon">
              <Mail size={17} />
              <input id="email" type="email" className={`input ${fieldErrors.email ? 'invalid' : ''}`} placeholder="you@example.com"
                value={form.email} onChange={set('email')} autoComplete="email" />
            </div>
            <FieldError msg={fieldErrors.email} />
          </div>
          <div className="field">
            <label htmlFor="password">Password</label>
            <div className="input-icon">
              <Lock size={17} />
              <input id="password" type={show ? 'text' : 'password'} className={`input ${fieldErrors.password ? 'invalid' : ''}`}
                placeholder="At least 8 characters" value={form.password} onChange={set('password')} autoComplete="new-password" />
              <button type="button" className="toggle" onClick={() => setShow((s) => !s)} aria-label="Show password">
                {show ? <EyeOff size={17} /> : <Eye size={17} />}
              </button>
            </div>
            {fieldErrors.password ? <FieldError msg={fieldErrors.password} />
              : <span className="hint">8–64 characters with an uppercase letter, a lowercase letter and a digit.</span>}
          </div>
          <button className="btn btn-primary btn-lg btn-block" disabled={busy} data-testid="register-submit">
            {busy ? <span className="spinner" /> : <>Create account <ArrowRight size={18} /></>}
          </button>
        </form>
      </div>
    </div>
  );
}
