import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, CreditCard, MapPin, ShieldCheck } from 'lucide-react';
import { useCart } from '../context/CartContext';

export default function Checkout() {
  const navigate = useNavigate();
  const {
    cartItems,
    subtotal,
    totalSavings,
    deliveryFee,
    grandTotal,
    selectedLocation,
    user,
    clearCart,
  } = useCart();

  const defaultCity = selectedLocation?.label?.split('—')[0]?.trim() || 'Bengaluru';
  const defaultPin = selectedLocation?.label?.split('—')[1]?.trim() || '560001';

  const [form, setForm] = useState({
    fullName: user?.name || '',
    phone: user?.phone || '',
    email: '',
    address: '',
    city: defaultCity,
    pincode: defaultPin,
    paymentMethod: 'cod',
  });

  const [errors, setErrors] = useState({});

  if (cartItems.length === 0) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-16 text-center">
        <div className="bg-white rounded-3xl border border-slate-200 p-10">
          <h1 className="font-display text-2xl font-extrabold text-slate-900">
            No items to checkout
          </h1>
          <p className="text-sm text-slate-500 mt-2 mb-6">
            Add groceries to your cart before proceeding to checkout.
          </p>
          <Link
            to="/products"
            className="inline-flex items-center gap-2 h-11 px-6 rounded-xl bg-emerald-700 text-white text-sm font-bold"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Shop Groceries</span>
          </Link>
        </div>
      </div>
    );
  }

  const validate = () => {
    const nextErrors = {};
    if (!form.fullName.trim()) nextErrors.fullName = 'Full name is required.';
    if (!form.phone.trim()) nextErrors.phone = 'Mobile number is required.';
    if (!form.address.trim()) nextErrors.address = 'Delivery address is required.';
    if (!form.city.trim()) nextErrors.city = 'City is required.';
    if (!/^\d{5,6}$/.test(form.pincode.trim())) {
      nextErrors.pincode = 'Enter a valid 5 or 6 digit pincode.';
    }
    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handlePlaceOrder = (e) => {
    e.preventDefault();
    if (!validate()) return;

    const orderId = `SC-${Date.now().toString().slice(-6)}`;
    const orderSnapshot = {
      orderId,
      placedAt: new Date().toLocaleString(),
      customer: { ...form },
      items: cartItems.map((item) => ({ ...item })),
      subtotal,
      totalSavings,
      deliveryFee,
      grandTotal,
      eta: selectedLocation?.eta || '15 mins',
    };

    try {
      window.sessionStorage.setItem('smartcart_last_order', JSON.stringify(orderSnapshot));
    } catch {
      // ignore storage errors
    }

    clearCart();
    navigate('/order-success', { state: { order: orderSnapshot } });
  };

  const handleChange = (field) => (e) => {
    setForm((prev) => ({ ...prev, [field]: e.target.value }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="pb-6 border-b border-slate-200 flex items-center justify-between">
        <div>
          <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-900">
            Checkout
          </h1>
          <p className="text-sm text-slate-500 mt-1">
            Confirm your delivery address and place your order
          </p>
        </div>
        <Link
          to="/cart"
          className="text-sm font-semibold text-emerald-700 hover:text-emerald-800 inline-flex items-center gap-1"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>Back to Cart</span>
        </Link>
      </div>

      <form
        onSubmit={handlePlaceOrder}
        noValidate
        className="mt-6 grid grid-cols-1 lg:grid-cols-12 gap-8 items-start"
      >
        {/* Left: Delivery Address & Payment UI */}
        <div className="lg:col-span-7 space-y-6">
          <div className="bg-white rounded-2xl border border-slate-200 p-6">
            <div className="flex items-center gap-2.5 mb-5">
              <MapPin className="w-5 h-5 text-emerald-700" />
              <h2 className="font-display text-lg font-extrabold text-slate-900">
                Delivery Address
              </h2>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label
                  htmlFor="full-name"
                  className="block text-xs font-bold text-slate-700 mb-1.5"
                >
                  Full Name *
                </label>
                <input
                  id="full-name"
                  data-testid="checkout-name"
                  type="text"
                  value={form.fullName}
                  onChange={handleChange('fullName')}
                  placeholder="Aarav Sharma"
                  className="w-full h-10 px-3.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600/20 focus:border-emerald-600"
                />
                {errors.fullName && (
                  <p className="text-xs text-rose-600 mt-1">{errors.fullName}</p>
                )}
              </div>

              <div>
                <label
                  htmlFor="phone"
                  className="block text-xs font-bold text-slate-700 mb-1.5"
                >
                  Mobile Number *
                </label>
                <input
                  id="phone"
                  data-testid="checkout-phone"
                  type="tel"
                  value={form.phone}
                  onChange={handleChange('phone')}
                  placeholder="+91 98765 43210"
                  className="w-full h-10 px-3.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600/20 focus:border-emerald-600"
                />
                {errors.phone && <p className="text-xs text-rose-600 mt-1">{errors.phone}</p>}
              </div>

              <div className="sm:col-span-2">
                <label
                  htmlFor="email"
                  className="block text-xs font-bold text-slate-700 mb-1.5"
                >
                  Email Address (Optional)
                </label>
                <input
                  id="email"
                  data-testid="checkout-email"
                  type="email"
                  value={form.email}
                  onChange={handleChange('email')}
                  placeholder="aarav@example.com"
                  className="w-full h-10 px-3.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600/20 focus:border-emerald-600"
                />
              </div>

              <div className="sm:col-span-2">
                <label
                  htmlFor="address"
                  className="block text-xs font-bold text-slate-700 mb-1.5"
                >
                  House / Flat No., Street Address *
                </label>
                <textarea
                  id="address"
                  data-testid="checkout-address"
                  rows={3}
                  value={form.address}
                  onChange={handleChange('address')}
                  placeholder="Flat 402, Greenview Residency, 12th Main Road, Indiranagar"
                  className="w-full p-3.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600/20 focus:border-emerald-600"
                />
                {errors.address && (
                  <p className="text-xs text-rose-600 mt-1">{errors.address}</p>
                )}
              </div>

              <div>
                <label htmlFor="city" className="block text-xs font-bold text-slate-700 mb-1.5">
                  City *
                </label>
                <input
                  id="city"
                  data-testid="checkout-city"
                  type="text"
                  value={form.city}
                  onChange={handleChange('city')}
                  className="w-full h-10 px-3.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600/20 focus:border-emerald-600"
                />
                {errors.city && <p className="text-xs text-rose-600 mt-1">{errors.city}</p>}
              </div>

              <div>
                <label
                  htmlFor="pincode"
                  className="block text-xs font-bold text-slate-700 mb-1.5"
                >
                  Pincode *
                </label>
                <input
                  id="pincode"
                  data-testid="checkout-pincode"
                  type="text"
                  value={form.pincode}
                  onChange={handleChange('pincode')}
                  className="w-full h-10 px-3.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600/20 focus:border-emerald-600"
                />
                {errors.pincode && (
                  <p className="text-xs text-rose-600 mt-1">{errors.pincode}</p>
                )}
              </div>
            </div>
          </div>

          {/* Payment Preference (UI Only) */}
          <div className="bg-white rounded-2xl border border-slate-200 p-6">
            <div className="flex items-center gap-2.5 mb-4">
              <CreditCard className="w-5 h-5 text-emerald-700" />
              <h2 className="font-display text-lg font-extrabold text-slate-900">
                Payment Method
              </h2>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              {[
                { id: 'cod', label: 'Cash / Pay on Delivery' },
                { id: 'upi', label: 'UPI (Demo)' },
                { id: 'card', label: 'Credit / Debit Card' },
              ].map((option) => (
                <label
                  key={option.id}
                  className={`flex items-center gap-2.5 p-3.5 rounded-xl border text-sm font-semibold cursor-pointer transition-colors ${
                    form.paymentMethod === option.id
                      ? 'border-emerald-600 bg-emerald-50 text-emerald-900'
                      : 'border-slate-200 text-slate-700 hover:bg-slate-50'
                  }`}
                >
                  <input
                    type="radio"
                    name="paymentMethod"
                    value={option.id}
                    checked={form.paymentMethod === option.id}
                    onChange={handleChange('paymentMethod')}
                    className="text-emerald-700 focus:ring-emerald-600"
                  />
                  <span>{option.label}</span>
                </label>
              ))}
            </div>
          </div>
        </div>

        {/* Right: Order Summary */}
        <aside className="lg:col-span-5 bg-white rounded-2xl border border-slate-200 p-6 sticky top-24">
          <h2 className="font-display text-lg font-extrabold text-slate-900 pb-4 border-b border-slate-100">
            Order Summary ({cartItems.length} {cartItems.length === 1 ? 'product' : 'products'})
          </h2>

          <ul className="divide-y divide-slate-100 max-h-72 overflow-y-auto my-4 pr-1">
            {cartItems.map((item) => (
              <li
                key={item.id}
                data-testid="checkout-item"
                className="py-3 flex items-center justify-between gap-3 text-sm"
              >
                <div className="min-w-0">
                  <div className="font-semibold text-slate-900 truncate">{item.name}</div>
                  <div className="text-xs text-slate-500">
                    {item.weight} · Qty {item.quantity} × ₹{item.price}
                  </div>
                </div>
                <div className="font-bold text-slate-900 shrink-0">
                  ₹{item.price * item.quantity}
                </div>
              </li>
            ))}
          </ul>

          <dl className="pt-4 border-t border-slate-200 space-y-2.5 text-sm">
            <div className="flex items-center justify-between text-slate-600">
              <dt>Items Subtotal</dt>
              <dd className="font-semibold text-slate-900">₹{subtotal}</dd>
            </div>
            {totalSavings > 0 && (
              <div className="flex items-center justify-between text-emerald-700">
                <dt>Savings</dt>
                <dd className="font-semibold">-₹{totalSavings}</dd>
              </div>
            )}
            <div className="flex items-center justify-between text-slate-600">
              <dt>Delivery Charges</dt>
              <dd data-testid="checkout-delivery" className="font-semibold text-slate-900">
                {deliveryFee === 0 ? (
                  <span className="text-emerald-700 font-bold">FREE</span>
                ) : (
                  `₹${deliveryFee}`
                )}
              </dd>
            </div>
            <div className="pt-3 border-t border-slate-200 flex items-center justify-between text-base font-extrabold text-slate-900">
              <dt>Total Payable</dt>
              <dd data-testid="checkout-total">₹{grandTotal}</dd>
            </div>
          </dl>

          <button
            type="submit"
            data-testid="place-order-button"
            className="mt-6 w-full h-12 rounded-xl bg-emerald-700 hover:bg-emerald-800 text-white text-sm font-bold shadow-sm transition-colors cursor-pointer"
          >
            Place Order · ₹{grandTotal}
          </button>

          <div className="mt-4 flex items-center justify-center gap-2 text-xs text-slate-400">
            <ShieldCheck className="w-4 h-4 text-emerald-700" />
            <span>Frontend Demo Checkout · No real payment charged</span>
          </div>
        </aside>
      </form>
    </div>
  );
}
