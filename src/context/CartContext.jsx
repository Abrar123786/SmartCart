import { createContext, useContext, useEffect, useMemo, useState } from 'react';

const CartContext = createContext(null);

const CART_STORAGE_KEY = 'smartcart_cart';
const LOCATION_STORAGE_KEY = 'smartcart_location';
const USER_STORAGE_KEY = 'smartcart_user';

export const DELIVERY_LOCATIONS = [
  { id: 'blr', label: 'Bengaluru — 560001', eta: '12 mins' },
  { id: 'bom', label: 'Mumbai — 400001', eta: '14 mins' },
  { id: 'del', label: 'Delhi NCR — 110001', eta: '15 mins' },
  { id: 'hyd', label: 'Hyderabad — 500001', eta: '12 mins' },
  { id: 'pnq', label: 'Pune — 411001', eta: '16 mins' },
  { id: 'maa', label: 'Chennai — 600001', eta: '15 mins' },
];

function readInitialCart() {
  try {
    const raw = window.localStorage.getItem(CART_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function readInitialLocation() {
  try {
    const raw = window.localStorage.getItem(LOCATION_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && parsed.label) return parsed;
    }
  } catch {
    // ignore storage errors
  }
  return DELIVERY_LOCATIONS[0];
}

function readInitialUser() {
  try {
    const raw = window.localStorage.getItem(USER_STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function CartProvider({ children }) {
  const [cartItems, setCartItems] = useState(readInitialCart);
  const [selectedLocation, setSelectedLocation] = useState(readInitialLocation);
  const [user, setUser] = useState(readInitialUser);

  useEffect(() => {
    try {
      window.localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(cartItems));
    } catch {
      // ignore quota errors
    }
  }, [cartItems]);

  useEffect(() => {
    try {
      window.localStorage.setItem(LOCATION_STORAGE_KEY, JSON.stringify(selectedLocation));
    } catch {
      // ignore storage errors
    }
  }, [selectedLocation]);

  useEffect(() => {
    try {
      if (user) {
        window.localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
      } else {
        window.localStorage.removeItem(USER_STORAGE_KEY);
      }
    } catch {
      // ignore storage errors
    }
  }, [user]);

  const addToCart = (product, quantity = 1) => {
    const qtyToAdd = Math.max(1, Number(quantity) || 1);
    setCartItems((prev) => {
      const existing = prev.find((item) => item.id === product.id);
      if (existing) {
        const nextQty = Math.min(product.stock ?? 99, existing.quantity + qtyToAdd);
        return prev.map((item) =>
          item.id === product.id ? { ...item, quantity: nextQty } : item
        );
      }
      return [
        ...prev,
        {
          id: product.id,
          name: product.name,
          brand: product.brand,
          category: product.category,
          price: product.price,
          originalPrice: product.originalPrice,
          weight: product.weight,
          image: product.image,
          stock: product.stock ?? 99,
          quantity: Math.min(product.stock ?? 99, qtyToAdd),
        },
      ];
    });
  };

  const updateQuantity = (productId, quantity) => {
    const nextQty = Number(quantity);
    if (!Number.isFinite(nextQty) || nextQty <= 0) {
      setCartItems((prev) => prev.filter((item) => item.id !== productId));
      return;
    }
    setCartItems((prev) =>
      prev.map((item) =>
        item.id === productId
          ? { ...item, quantity: Math.min(item.stock ?? 99, nextQty) }
          : item
      )
    );
  };

  const incrementQuantity = (productId) => {
    setCartItems((prev) =>
      prev.map((item) =>
        item.id === productId
          ? { ...item, quantity: Math.min(item.stock ?? 99, item.quantity + 1) }
          : item
      )
    );
  };

  const decrementQuantity = (productId) => {
    setCartItems((prev) =>
      prev.flatMap((item) => {
        if (item.id !== productId) return [item];
        if (item.quantity <= 1) return [];
        return [{ ...item, quantity: item.quantity - 1 }];
      })
    );
  };

  const removeFromCart = (productId) => {
    setCartItems((prev) => prev.filter((item) => item.id !== productId));
  };

  const clearCart = () => {
    setCartItems([]);
  };

  const getItemQuantity = (productId) => {
    const found = cartItems.find((item) => item.id === productId);
    return found ? found.quantity : 0;
  };

  const summary = useMemo(() => {
    const totalItems = cartItems.reduce((sum, item) => sum + item.quantity, 0);
    const subtotal = cartItems.reduce((sum, item) => sum + item.price * item.quantity, 0);
    const originalSubtotal = cartItems.reduce(
      (sum, item) => sum + (item.originalPrice || item.price) * item.quantity,
      0
    );
    const totalSavings = Math.max(0, originalSubtotal - subtotal);
    const freeDeliveryThreshold = 499;
    const deliveryFee = subtotal === 0 ? 0 : subtotal >= freeDeliveryThreshold ? 0 : 25;
    const grandTotal = subtotal + deliveryFee;

    return {
      totalItems,
      subtotal,
      originalSubtotal,
      totalSavings,
      deliveryFee,
      freeDeliveryThreshold,
      grandTotal,
    };
  }, [cartItems]);

  const value = {
    cartItems,
    addToCart,
    updateQuantity,
    incrementQuantity,
    decrementQuantity,
    removeFromCart,
    clearCart,
    getItemQuantity,
    selectedLocation,
    setSelectedLocation,
    user,
    setUser,
    ...summary,
  };

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) {
    throw new Error('useCart must be used within a CartProvider');
  }
  return ctx;
}
