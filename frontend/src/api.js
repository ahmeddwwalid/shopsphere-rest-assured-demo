import { useEffect, useState } from 'react';

// Thin wrapper around fetch for the Spring Boot REST API.
// All business rules live in the backend; this file only sends requests and surfaces errors.

const TOKEN_KEY = 'shopsphere_token';

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (t) => localStorage.setItem(TOKEN_KEY, t),
  clear: () => localStorage.removeItem(TOKEN_KEY),
};

export class ApiError extends Error {
  constructor(status, message, fieldErrors) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors || {};
  }
}

let onUnauthorized = () => {};
export const setUnauthorizedHandler = (fn) => { onUnauthorized = fn; };

async function request(method, path, body) {
  const headers = { Accept: 'application/json' };
  const token = tokenStore.get();
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  let res;
  try {
    res = await fetch(`/api${path}`, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined });
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Is the backend running on port 8080?');
  }

  const text = await res.text();
  const data = text ? safeJson(text) : null;
  if (!res.ok) {
    if (res.status === 401 && token) onUnauthorized();
    throw new ApiError(res.status, data?.message || `Request failed (${res.status})`, data?.fieldErrors);
  }
  return data;
}

function safeJson(text) {
  try { return JSON.parse(text); } catch { return { message: text }; }
}

const qs = (params) => {
  const s = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => { if (v !== undefined && v !== null && v !== '') s.set(k, v); });
  const str = s.toString();
  return str ? `?${str}` : '';
};

export const api = {
  // Auth
  register: (data) => request('POST', '/auth/register', data),
  login: (data) => request('POST', '/auth/login', data),
  me: () => request('GET', '/auth/me'),

  // Products
  products: (params = {}) => request('GET', `/products${qs(params)}`),
  product: (id) => request('GET', `/products/${id}`),
  categories: () => request('GET', '/products/categories'),
  createProduct: (data) => request('POST', '/products', data),
  updateProduct: (id, data) => request('PUT', `/products/${id}`, data),
  deleteProduct: (id) => request('DELETE', `/products/${id}`),

  // Cart
  cart: () => request('GET', '/cart'),
  addToCart: (productId, quantity) => request('POST', '/cart', { productId, quantity }),
  updateCartItem: (itemId, quantity) => request('PUT', `/cart/${itemId}`, { quantity }),
  removeCartItem: (itemId) => request('DELETE', `/cart/${itemId}`),

  // Orders
  placeOrder: (data) => request('POST', '/orders', data),
  orders: (all = false) => request('GET', `/orders${all ? '?all=true' : ''}`),
  order: (id) => request('GET', `/orders/${id}`),
  cancelOrder: (id) => request('POST', `/orders/${id}/cancel`),
  updateOrderStatus: (id, status) => request('PATCH', `/orders/${id}/status`, { status }),

  // Coupons
  validateCoupon: (code, orderAmount) => request('POST', '/coupons/validate', { code, orderAmount }),
  coupons: () => request('GET', '/coupons'),
  createCoupon: (data) => request('POST', '/coupons', data),

  // Admin
  stats: () => request('GET', '/admin/stats'),
};

/** Prices are in Egyptian pounds, e.g. "EGP 6,499" or "EGP 49.99". */
export const money = (v) => {
  const n = Number(v || 0);
  const whole = Math.abs(n % 1) < 0.005;
  return `EGP ${n.toLocaleString('en-US', { minimumFractionDigits: whole ? 0 : 2, maximumFractionDigits: 2 })}`;
};

// Store settings (currency, shipping rule, cart limit) come from GET /api/store so they are defined once, in the backend.
const STORE_DEFAULTS = { currency: 'EGP', freeShippingThreshold: 2500, shippingFee: 85, maxQuantityPerItem: 10 };
let storePromise;
export function loadStore() {
  if (!storePromise) storePromise = request('GET', '/store').catch(() => STORE_DEFAULTS);
  return storePromise;
}
export function useStore() {
  const [store, setStore] = useState(STORE_DEFAULTS);
  useEffect(() => { let on = true; loadStore().then((s) => on && setStore(s)); return () => { on = false; }; }, []);
  return store;
}

export const formatDate = (iso) =>
  iso ? new Date(iso).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' }) : '';

export const FALLBACK_IMG =
  'data:image/svg+xml;utf8,' +
  encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400"><rect width="400" height="400" fill="#ececf3"/><path d="M150 250l40-50 30 35 25-30 55 45z" fill="#c9c9d9"/><circle cx="170" cy="160" r="20" fill="#c9c9d9"/></svg>');

export const unsplash = (id, w = 1200) => `https://images.unsplash.com/photo-${id}?w=${w}&q=80&auto=format&fit=crop`;
