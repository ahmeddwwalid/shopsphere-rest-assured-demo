import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../api';
import { useAuth } from './AuthContext';
import { useToast } from './ToastContext';

const CartContext = createContext(null);
const EMPTY = { items: [], totalItems: 0, subtotal: 0 };

export function CartProvider({ children }) {
  const { user } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [cart, setCart] = useState(EMPTY);
  const [loading, setLoading] = useState(false);
  const [drawerOpen, setDrawerOpen] = useState(false);

  const refresh = useCallback(async () => {
    if (!user) { setCart(EMPTY); return; }
    setLoading(true);
    try { setCart(await api.cart()); } catch { setCart(EMPTY); } finally { setLoading(false); }
  }, [user]);

  useEffect(() => { refresh(); }, [refresh]);

  const add = async (product, quantity = 1, openDrawer = true) => {
    if (!user) {
      toast.info('Please sign in to add items to your cart');
      navigate('/login', { state: { from: `/products/${product.id}` } });
      return false;
    }
    try {
      setCart(await api.addToCart(product.id, quantity));
      toast.success(`${product.name} added to cart`);
      if (openDrawer) setDrawerOpen(true);
      return true;
    } catch (e) {
      toast.error(e.message);
      return false;
    }
  };

  const update = async (itemId, quantity) => {
    try { setCart(await api.updateCartItem(itemId, quantity)); } catch (e) { toast.error(e.message); }
  };

  const remove = async (itemId) => {
    try { setCart(await api.removeCartItem(itemId)); toast.success('Item removed from cart'); } catch (e) { toast.error(e.message); }
  };

  return (
    <CartContext.Provider value={{ cart, loading, refresh, add, update, remove, drawerOpen, setDrawerOpen }}>
      {children}
    </CartContext.Provider>
  );
}

export const useCart = () => useContext(CartContext);
