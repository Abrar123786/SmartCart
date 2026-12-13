import { Link, useLocation } from 'react-router-dom';
import { CheckCircle2, PackageCheck, ShoppingBag } from 'lucide-react';

function readStoredOrder() {
  try {
    const raw = window.sessionStorage.getItem('smartcart_last_order');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export default function OrderSuccess() {
  const location = useLocation();
  const order = location.state?.order || readStoredOrder();

  return (
    <div className="max-w-3xl mx-auto px-4 sm:px-6 py-12">
      <div
        data-testid="order-success"
        className="bg-white rounded-3xl border border-emerald-200 shadow-sm p-8 sm:p-10 text-center"
      >
        <div className="w-16 h-16 rounded-full bg-emerald-100 text-emerald-700 flex items-center justify-center mx-auto mb-4">
          <CheckCircle2 className="w-9 h-9" />
        </div>

        <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-900">
          Order Placed Successfully!
        </h1>
        <p className="text-sm text-slate-600 mt-2">
          Thank you for shopping with SmartCart. Your groceries are being packed fresh.
        </p>

        {order && (
          <div className="mt-7 text-left bg-slate-50 rounded-2xl border border-slate-200 p-5 sm:p-6 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2 pb-4 border-b border-slate-200">
              <div>
                <div className="text-xs text-slate-500">Order Reference</div>
                <div
                  data-testid="order-id"
                  className="text-base font-extrabold text-emerald-700"
                >
                  {order.orderId}
                </div>
              </div>
              <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-emerald-100 text-emerald-800 text-xs font-bold">
                <PackageCheck className="w-4 h-4" />
                <span>Estimated Delivery: {order.eta}</span>
              </div>
            </div>

            <div className="text-sm">
              <div className="text-xs font-bold uppercase tracking-wider text-slate-400 mb-1">
                Delivering To
              </div>
              <div className="font-semibold text-slate-900">{order.customer.fullName}</div>
              <div className="text-slate-600">
                {order.customer.address}, {order.customer.city} — {order.customer.pincode}
              </div>
              <div className="text-slate-500 text-xs mt-0.5">Phone: {order.customer.phone}</div>
            </div>

            <div className="pt-3 border-t border-slate-200">
              <div className="text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">
                Items Ordered ({order.items.length})
              </div>
              <ul className="space-y-1.5 text-sm">
                {order.items.map((item) => (
                  <li key={item.id} className="flex items-center justify-between text-slate-700">
                    <span>
                      {item.name} × {item.quantity}
                    </span>
                    <span className="font-semibold text-slate-900">
                      ₹{item.price * item.quantity}
                    </span>
                  </li>
                ))}
              </ul>
              <div className="mt-3 pt-3 border-t border-slate-200 flex items-center justify-between text-base font-extrabold text-slate-900">
                <span>Total Paid</span>
                <span>₹{order.grandTotal}</span>
              </div>
            </div>
          </div>
        )}

        <div className="mt-8 flex flex-wrap items-center justify-center gap-3">
          <Link
            to="/products"
            data-testid="continue-shopping"
            className="h-11 px-6 rounded-xl bg-emerald-700 hover:bg-emerald-800 text-white text-sm font-bold inline-flex items-center gap-2 transition-colors"
          >
            <ShoppingBag className="w-4 h-4" />
            <span>Continue Shopping</span>
          </Link>
          <Link
            to="/"
            className="h-11 px-5 rounded-xl border border-slate-200 hover:bg-slate-50 text-slate-800 text-sm font-semibold inline-flex items-center"
          >
            Back to Home
          </Link>
        </div>
      </div>
    </div>
  );
}
