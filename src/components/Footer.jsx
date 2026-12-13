import { Link } from 'react-router-dom';
import { ShoppingBasket, Mail, Phone, MapPin, ShieldCheck, Truck } from 'lucide-react';
import { CATEGORIES } from '../data/categories';

export default function Footer() {
  return (
    <footer className="bg-slate-900 text-slate-300 mt-16 border-t border-slate-800">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-8">
          {/* Brand Summary */}
          <div>
            <Link to="/" className="inline-flex items-center gap-2.5 text-white mb-4">
              <div className="w-9 h-9 rounded-xl bg-emerald-600 flex items-center justify-center">
                <ShoppingBasket className="w-5 h-5 text-white" />
              </div>
              <span className="font-display font-extrabold text-xl tracking-tight">
                Smart<span className="text-emerald-400">Cart</span>
              </span>
            </Link>
            <p className="text-sm text-slate-400 leading-relaxed mb-4">
              Your intelligent everyday grocery store delivering farm-fresh produce, pantry staples,
              and household essentials at transparent prices.
            </p>
            <div className="flex items-center gap-4 text-xs text-slate-400">
              <span className="inline-flex items-center gap-1.5">
                <Truck className="w-4 h-4 text-emerald-400" />
                Express Delivery
              </span>
              <span className="inline-flex items-center gap-1.5">
                <ShieldCheck className="w-4 h-4 text-emerald-400" />
                Quality Assured
              </span>
            </div>
          </div>

          {/* Categories */}
          <div>
            <h4 className="text-sm font-bold text-white uppercase tracking-wider mb-4">
              Shop Categories
            </h4>
            <ul className="space-y-2 text-sm">
              {CATEGORIES.map((cat) => (
                <li key={cat.id}>
                  <Link
                    to={`/products?category=${encodeURIComponent(cat.slug)}`}
                    className="text-slate-400 hover:text-emerald-400 transition-colors"
                  >
                    {cat.name}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          {/* Quick Links */}
          <div>
            <h4 className="text-sm font-bold text-white uppercase tracking-wider mb-4">
              Quick Links
            </h4>
            <ul className="space-y-2 text-sm">
              <li>
                <Link to="/" className="text-slate-400 hover:text-emerald-400 transition-colors">
                  Home
                </Link>
              </li>
              <li>
                <Link
                  to="/products"
                  className="text-slate-400 hover:text-emerald-400 transition-colors"
                >
                  All Groceries
                </Link>
              </li>
              <li>
                <Link
                  to="/products?sort=discount-desc"
                  className="text-slate-400 hover:text-emerald-400 transition-colors"
                >
                  Best Deals
                </Link>
              </li>
              <li>
                <Link
                  to="/products?sort=rating-desc"
                  className="text-slate-400 hover:text-emerald-400 transition-colors"
                >
                  Top Rated Products
                </Link>
              </li>
              <li>
                <Link
                  to="/cart"
                  className="text-slate-400 hover:text-emerald-400 transition-colors"
                >
                  Shopping Cart
                </Link>
              </li>
              <li>
                <Link
                  to="/checkout"
                  className="text-slate-400 hover:text-emerald-400 transition-colors"
                >
                  Checkout
                </Link>
              </li>
            </ul>
          </div>

          {/* Contact */}
          <div>
            <h4 className="text-sm font-bold text-white uppercase tracking-wider mb-4">
              Customer Support
            </h4>
            <ul className="space-y-3 text-sm text-slate-400">
              <li className="flex items-start gap-2.5">
                <Mail className="w-4 h-4 text-emerald-400 mt-0.5 shrink-0" />
                <span>support@smartcart.in</span>
              </li>
              <li className="flex items-start gap-2.5">
                <Phone className="w-4 h-4 text-emerald-400 mt-0.5 shrink-0" />
                <span>+91 80 4567 8900 (7 AM – 11 PM)</span>
              </li>
              <li className="flex items-start gap-2.5">
                <MapPin className="w-4 h-4 text-emerald-400 mt-0.5 shrink-0" />
                <span>Indiranagar 100 Feet Rd, Bengaluru 560038</span>
              </li>
            </ul>
          </div>
        </div>

        <div className="mt-10 pt-6 border-t border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-slate-500">
          <p>© {new Date().getFullYear()} SmartCart Groceries. All rights reserved.</p>
          <p>Frontend E-Commerce Storefront · LocalStorage Persistent Cart</p>
        </div>
      </div>
    </footer>
  );
}
