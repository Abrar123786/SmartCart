import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, ArrowRight, Minus, Plus, ShoppingBag, Trash2 } from 'lucide-react';
import { useCart } from '../context/CartContext';

export default function Cart() {
  const navigate = useNavigate();
  const {
    cartItems,
    incrementQuantity,
    decrementQuantity,
    removeFromCart,
    clearCart,
    totalItems,
    subtotal,
    totalSavings,
    deliveryFee,
    freeDeliveryThreshold,
    grandTotal,
  } = useCart();

  if (cartItems.length === 0) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-16 text-center">
        <div
          data-testid="empty-cart"
          className="bg-white rounded-3xl border border-slate-200 p-10 sm:p-14 shadow-xs"
        >
          <div className="w-16 h-16 rounded-2xl bg-emerald-50 text-emerald-700 flex items-center justify-center mx-auto mb-4">
            <ShoppingBag className="w-8 h-8" />
          </div>
          <h1 className="font-display text-2xl font-extrabold text-slate-900">
            Your SmartCart is empty
          </h1>
          <p className="text-sm text-slate-500 mt-2 max-w-md mx-auto">
            Looks like you haven&apos;t added any groceries yet. Explore fresh produce, dairy,
            snacks, and daily staples.
          </p>
          <Link
            to="/products"
            data-testid="continue-shopping"
            className="mt-6 inline-flex items-center gap-2 h-11 px-6 rounded-xl bg-emerald-700 hover:bg-emerald-800 text-white text-sm font-bold transition-colors"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Continue Shopping</span>
          </Link>
        </div>
      </div>
    );
  }

  const remainingForFreeDelivery = Math.max(0, freeDeliveryThreshold - subtotal);

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="flex flex-wrap items-center justify-between gap-4 pb-6 border-b border-slate-200">
        <div>
          <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-900">
            Shopping Cart
          </h1>
          <p className="text-sm text-slate-500 mt-1">
            {totalItems} {totalItems === 1 ? 'item' : 'items'} in your basket
          </p>
        </div>
        <button
          type="button"
          onClick={clearCart}
          data-testid="clear-cart-button"
          className="text-xs font-semibold text-rose-600 hover:text-rose-700 px-3 py-1.5 rounded-lg hover:bg-rose-50 transition-colors cursor-pointer"
        >
          Clear Cart
        </button>
      </div>

      <div className="mt-6 grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        {/* Cart Items List */}
        <div className="lg:col-span-8 space-y-3">
          {cartItems.map((item) => (
            <div
              key={item.id}
              data-testid="cart-item"
              data-product-id={item.id}
              className="bg-white rounded-2xl border border-slate-200 p-4 sm:p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
            >
              <div className="flex items-center gap-4 min-w-0">
                <Link
                  to={`/product/${item.id}`}
                  className="w-20 h-20 rounded-xl bg-slate-50 border border-slate-100 p-2 shrink-0 flex items-center justify-center"
                >
                  <img
                    src={item.image}
                    alt={item.name}
                    className="w-full h-full object-contain"
                  />
                </Link>
                <div className="min-w-0">
                  <div className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
                    {item.brand}
                  </div>
                  <Link
                    to={`/product/${item.id}`}
                    data-testid="product-name"
                    className="text-sm sm:text-base font-bold text-slate-900 hover:text-emerald-700 block truncate"
                  >
                    {item.name}
                  </Link>
                  <div className="text-xs text-slate-500 mt-0.5">{item.weight}</div>
                  <div className="mt-1 flex items-center gap-2 text-xs">
                    <span data-testid="product-price" className="font-bold text-slate-800">
                      ₹{item.price}
                    </span>
                    <span className="text-slate-400">per unit</span>
                  </div>
                </div>
              </div>

              <div className="flex items-center justify-between sm:justify-end gap-4 sm:gap-6 pt-3 sm:pt-0 border-t sm:border-t-0 border-slate-100">
                {/* Quantity Selector */}
                <div
                  data-testid="quantity-selector"
                  data-product-id={item.id}
                  className="inline-flex items-center rounded-xl border border-slate-200 bg-slate-50 h-9"
                >
                  <button
                    type="button"
                    data-testid="decrease-quantity"
                    data-product-id={item.id}
                    aria-label={`Decrease quantity of ${item.name}`}
                    onClick={() => decrementQuantity(item.id)}
                    className="w-8 h-full flex items-center justify-center text-slate-700 hover:bg-slate-200/70 rounded-l-xl cursor-pointer"
                  >
                    <Minus className="w-3.5 h-3.5" />
                  </button>
                  <span
                    data-testid="quantity-value"
                    className="w-9 text-center text-sm font-bold text-slate-900"
                  >
                    {item.quantity}
                  </span>
                  <button
                    type="button"
                    data-testid="increase-quantity"
                    data-product-id={item.id}
                    aria-label={`Increase quantity of ${item.name}`}
                    onClick={() => incrementQuantity(item.id)}
                    className="w-8 h-full flex items-center justify-center text-slate-700 hover:bg-slate-200/70 rounded-r-xl cursor-pointer"
                  >
                    <Plus className="w-3.5 h-3.5" />
                  </button>
                </div>

                {/* Subtotal */}
                <div className="text-right min-w-16">
                  <div className="text-[11px] text-slate-400">Subtotal</div>
                  <div
                    data-testid="item-subtotal"
                    className="text-base font-extrabold text-slate-900"
                  >
                    ₹{item.price * item.quantity}
                  </div>
                </div>

                {/* Remove */}
                <button
                  type="button"
                  data-testid="remove-item"
                  data-product-id={item.id}
                  aria-label={`Remove ${item.name} from cart`}
                  onClick={() => removeFromCart(item.id)}
                  className="p-2 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50 transition-colors cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))}

          <div className="pt-2">
            <Link
              to="/products"
              data-testid="continue-shopping"
              className="inline-flex items-center gap-2 text-sm font-semibold text-emerald-700 hover:text-emerald-800"
            >
              <ArrowLeft className="w-4 h-4" />
              <span>Continue Shopping</span>
            </Link>
          </div>
        </div>

        {/* Cart Summary */}
        <aside className="lg:col-span-4 bg-white rounded-2xl border border-slate-200 p-6 sticky top-24">
          <h2 className="font-display text-lg font-extrabold text-slate-900 pb-4 border-b border-slate-100">
            Bill Details
          </h2>

          {remainingForFreeDelivery > 0 ? (
            <div className="mt-4 p-3 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900">
              Add groceries worth <strong>₹{remainingForFreeDelivery}</strong> more to unlock{' '}
              <strong>FREE delivery</strong>.
            </div>
          ) : (
            <div className="mt-4 p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-xs text-emerald-800 font-medium">
              You have unlocked <strong>FREE express delivery</strong> on this order!
            </div>
          )}

          <dl className="mt-5 space-y-3 text-sm">
            <div className="flex items-center justify-between text-slate-600">
              <dt>Items Subtotal ({totalItems})</dt>
              <dd data-testid="cart-subtotal" className="font-semibold text-slate-900">
                ₹{subtotal}
              </dd>
            </div>

            {totalSavings > 0 && (
              <div className="flex items-center justify-between text-emerald-700">
                <dt>Total Discount Savings</dt>
                <dd className="font-semibold">-₹{totalSavings}</dd>
              </div>
            )}

            <div className="flex items-center justify-between text-slate-600">
              <dt>Delivery Charges</dt>
              <dd data-testid="delivery-charge" className="font-semibold text-slate-900">
                {deliveryFee === 0 ? (
                  <span className="text-emerald-700 font-bold">FREE</span>
                ) : (
                  `₹${deliveryFee}`
                )}
              </dd>
            </div>

            <div className="pt-3 border-t border-slate-200 flex items-center justify-between text-base font-extrabold text-slate-900">
              <dt>Total Amount</dt>
              <dd data-testid="cart-total">₹{grandTotal}</dd>
            </div>
          </dl>

          <button
            type="button"
            data-testid="checkout-button"
            onClick={() => navigate('/checkout')}
            className="mt-6 w-full h-12 rounded-xl bg-emerald-700 hover:bg-emerald-800 text-white text-sm font-bold inline-flex items-center justify-center gap-2 shadow-sm transition-colors cursor-pointer"
          >
            <span>Proceed to Checkout</span>
            <ArrowRight className="w-4 h-4" />
          </button>
        </aside>
      </div>
    </div>
  );
}
