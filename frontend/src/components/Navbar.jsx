import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { LayoutDashboard, LogOut, Menu, Package, Search, ShoppingBag, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import Logo from './Logo';

export function Brand({ light = false }) {
  return (
    <Link to="/" className="brand" aria-label="ShopSphere home">
      <Logo light={light} />
    </Link>
  );
}

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth();
  const { cart, setDrawerOpen } = useCart();
  const navigate = useNavigate();
  const [term, setTerm] = useState('');
  const [menuOpen, setMenuOpen] = useState(false);
  const [userOpen, setUserOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);
  const menuRef = useRef(null);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 10);
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  useEffect(() => {
    const close = (e) => { if (menuRef.current && !menuRef.current.contains(e.target)) setUserOpen(false); };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const submit = (e) => {
    e.preventDefault();
    navigate(`/products${term.trim() ? `?search=${encodeURIComponent(term.trim())}` : ''}`);
  };

  const initials = user?.fullName?.split(' ').map((p) => p[0]).slice(0, 2).join('').toUpperCase();

  return (
    <>
      <div className="ticker" aria-label="Store announcements">
        <div className="ticker-track">
          {[0, 1].map((k) => (
            <span key={k} aria-hidden={k === 1}>
              <span>Free shipping over <b>EGP 2,500</b></span>
              <span>New here? <b>WELCOME10</b> = 10% off</span>
              <span><b>SAVE20</b> · 20% off orders EGP 2,000+</span>
              <span>30-day free returns</span>
              <span><b>FLAT250</b> · EGP 250 off orders EGP 1,500+</span>
              <span>Ships within 24 hours</span>
            </span>
          ))}
        </div>
      </div>
      <header className={`navbar ${scrolled ? 'scrolled' : ''}`}>
        <div className="container">
          <button className="icon-btn menu-toggle" onClick={() => setMenuOpen((o) => !o)} aria-label="Menu"><Menu size={18} /></button>
          <Brand />
          <nav className={`nav-links ${menuOpen ? 'open' : ''}`} onClick={() => setMenuOpen(false)}>
            <NavLink to="/" end>Home</NavLink>
            <NavLink to="/products">Shop</NavLink>
            {user && <NavLink to="/orders">My Orders</NavLink>}
            {isAdmin && <NavLink to="/admin">Dashboard</NavLink>}
          </nav>

          <form className="nav-search" onSubmit={submit} role="search">
            <Search size={17} />
            <input value={term} onChange={(e) => setTerm(e.target.value)} placeholder="Search headphones, sneakers…" aria-label="Search products" />
          </form>

          <div className="nav-actions">
            <button type="button" className="icon-btn cart-btn" aria-label="Cart" data-testid="nav-cart"
              onClick={() => (user ? setDrawerOpen(true) : navigate('/login'))}>
              <ShoppingBag size={18} />
              {cart.totalItems > 0 && <span key={cart.totalItems} className="badge-count bump">{cart.totalItems}</span>}
            </button>
            {user ? (
              <div className="user-menu" ref={menuRef}>
                <button className="user-chip" onClick={() => setUserOpen((o) => !o)}>
                  <span className="avatar">{initials}</span>
                  <span className="uname">{user.fullName.split(' ')[0]}</span>
                </button>
                {userOpen && (
                  <div className="dropdown" onClick={() => setUserOpen(false)}>
                    <div className="who"><b>{user.fullName}</b><small>{user.email}</small></div>
                    <Link to="/orders"><Package size={16} /> My orders</Link>
                    {isAdmin && <Link to="/admin"><LayoutDashboard size={16} /> Admin dashboard</Link>}
                    <button onClick={() => { logout(); navigate('/'); }}><LogOut size={16} /> Sign out</button>
                  </div>
                )}
              </div>
            ) : (
              <Link to="/login" className="btn btn-dark btn-sm"><User size={16} /> Sign in</Link>
            )}
          </div>
        </div>
      </header>
    </>
  );
}
