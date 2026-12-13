import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ChevronDown,
  MapPin,
  ShoppingBasket,
  ShoppingCart,
  User,
  Menu,
  X,
  LogOut,
  Check,
} from 'lucide-react';
import SearchBar from './SearchBar';
import { CATEGORIES } from '../data/categories';
import { DELIVERY_LOCATIONS, useCart } from '../context/CartContext';

export default function Navbar() {
  const navigate = useNavigate();
  const { totalItems, subtotal, selectedLocation, setSelectedLocation, user, setUser } =
    useCart();

  const [locationOpen, setLocationOpen] = useState(false);
  const [categoriesOpen, setCategoriesOpen] = useState(false);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [loginModalOpen, setLoginModalOpen] = useState(false);
  const [loginName, setLoginName] = useState('');
  const [loginPhone, setLoginPhone] = useState('');

  const handleLoginSubmit = (e) => {
    e.preventDefault();
    const displayName = loginName.trim() || 'Smart Shopper';
    setUser({ name: displayName, phone: loginPhone.trim() || '+91 98765 43210' });
    setLoginModalOpen(false);
    setLoginName('');
    setLoginPhone('');
  };

  const handleLogout = () => {
    setUser(null);
  };

  return (
    <>
      <header className="sticky top-0 z-40 bg-white border-b border-slate-200 shadow-xs">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between gap-3 h-18 py-3">
            {/* Brand + Location */}
            <div className="flex items-center gap-4 shrink-0">
              <Link
                to="/"
                data-testid="brand-logo"
                className="flex items-center gap-2.5 group focus:outline-none"
              >
                <div className="w-10 h-10 rounded-xl bg-emerald-700 text-white flex items-center justify-center shadow-xs group-hover:bg-emerald-800 transition-colors">
                  <ShoppingBasket className="w-5 h-5" />
                </div>
                <div className="leading-tight">
                  <span className="font-display font-extrabold text-xl tracking-tight text-slate-900">
                    Smart<span className="text-emerald-700">Cart</span>
                  </span>
                  <span className="block text-[10px] font-semibold uppercase tracking-wider text-emerald-700">
                    Smart Groceries
                  </span>
                </div>
              </Link>

              {/* Location Selector */}
              <div className="relative hidden lg:block pl-4 border-l border-slate-200">
                <button
                  type="button"
                  data-testid="location-selector"
                  onClick={() => {
                    setLocationOpen((v) => !v);
                    setCategoriesOpen(false);
                  }}
                  className="flex items-center gap-2 text-left rounded-lg px-2.5 py-1.5 hover:bg-slate-50 transition-colors cursor-pointer"
                >
                  <MapPin className="w-4 h-4 text-emerald-700 shrink-0" />
                  <div>
                    <div className="text-xs font-bold text-slate-900 leading-none">
                      Delivery in {selectedLocation.eta}
                    </div>
                    <div className="text-xs text-slate-500 mt-0.5 flex items-center gap-1">
                      <span>{selectedLocation.label}</span>
                      <ChevronDown className="w-3.5 h-3.5" />
                    </div>
                  </div>
                </button>

                {locationOpen && (
                  <div
                    data-testid="location-dropdown"
                    className="absolute left-0 mt-2 w-64 rounded-xl bg-white border border-slate-200 shadow-lg py-2 z-50"
                  >
                    <div className="px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                      Select Delivery Location
                    </div>
                    {DELIVERY_LOCATIONS.map((loc) => {
                      const active = loc.id === selectedLocation.id;
                      return (
                        <button
                          key={loc.id}
                          type="button"
                          onClick={() => {
                            setSelectedLocation(loc);
                            setLocationOpen(false);
                          }}
                          className={`w-full px-3 py-2 text-left text-sm flex items-center justify-between hover:bg-emerald-50 transition-colors cursor-pointer ${
                            active ? 'text-emerald-700 font-semibold bg-emerald-50/60' : 'text-slate-700'
                          }`}
                        >
                          <div>
                            <div>{loc.label}</div>
                            <div className="text-xs text-slate-400">ETA: {loc.eta}</div>
                          </div>
                          {active && <Check className="w-4 h-4 text-emerald-700" />}
                        </button>
                      );
                    })}
                  </div>
                )}
              </div>
            </div>

            {/* Search Bar (Desktop & Tablet) */}
            <div className="hidden md:flex flex-1 max-w-xl mx-2">
              <SearchBar />
            </div>

            {/* Navigation Actions */}
            <div className="flex items-center gap-2 sm:gap-3 shrink-0">
              {/* Categories Dropdown */}
              <div className="relative hidden md:block">
                <button
                  type="button"
                  data-testid="nav-categories"
                  onClick={() => {
                    setCategoriesOpen((v) => !v);
                    setLocationOpen(false);
                  }}
                  className="h-10 px-3 rounded-xl text-sm font-semibold text-slate-700 hover:bg-slate-100 flex items-center gap-1.5 transition-colors cursor-pointer"
                >
                  <span>Categories</span>
                  <ChevronDown className="w-4 h-4 text-slate-500" />
                </button>

                {categoriesOpen && (
                  <div className="absolute right-0 mt-2 w-64 rounded-xl bg-white border border-slate-200 shadow-lg py-2 z-50">
                    <Link
                      to="/products"
                      onClick={() => setCategoriesOpen(false)}
                      className="block px-4 py-2 text-sm font-semibold text-emerald-700 hover:bg-emerald-50"
                    >
                      All Grocery Products
                    </Link>
                    <div className="my-1 border-t border-slate-100" />
                    {CATEGORIES.map((cat) => (
                      <Link
                        key={cat.id}
                        to={`/products?category=${encodeURIComponent(cat.slug)}`}
                        onClick={() => setCategoriesOpen(false)}
                        className="block px-4 py-2 text-sm text-slate-700 hover:bg-emerald-50 hover:text-emerald-700 transition-colors"
                      >
                        {cat.name}
                      </Link>
                    ))}
                  </div>
                )}
              </div>

              <Link
                to="/products"
                data-testid="nav-products"
                className="hidden xl:inline-flex h-10 px-3 items-center rounded-xl text-sm font-semibold text-slate-700 hover:bg-slate-100 transition-colors"
              >
                Shop All
              </Link>

              {/* Login Button (UI Only) */}
              {user ? (
                <div className="hidden sm:flex items-center gap-1.5">
                  <span
                    data-testid="logged-in-user"
                    className="h-10 px-3 rounded-xl bg-slate-100 text-slate-800 text-sm font-semibold inline-flex items-center gap-1.5"
                  >
                    <User className="w-4 h-4 text-emerald-700" />
                    <span className="max-w-24 truncate">{user.name}</span>
                  </span>
                  <button
                    type="button"
                    onClick={handleLogout}
                    aria-label="Log out"
                    title="Log out"
                    className="h-10 w-10 rounded-xl border border-slate-200 text-slate-500 hover:text-slate-800 hover:bg-slate-50 inline-flex items-center justify-center cursor-pointer"
                  >
                    <LogOut className="w-4 h-4" />
                  </button>
                </div>
              ) : (
                <button
                  type="button"
                  data-testid="login-button"
                  onClick={() => setLoginModalOpen(true)}
                  className="hidden sm:inline-flex h-10 px-3.5 rounded-xl border border-slate-200 hover:border-slate-300 hover:bg-slate-50 text-sm font-semibold text-slate-800 items-center gap-1.5 transition-colors cursor-pointer"
                >
                  <User className="w-4 h-4 text-slate-600" />
                  <span>Login</span>
                </button>
              )}

              {/* Cart Button */}
              <button
                type="button"
                id="cart-button"
                data-testid="cart-button"
                onClick={() => navigate('/cart')}
                className="h-10 px-3.5 sm:px-4 rounded-xl bg-emerald-700 hover:bg-emerald-800 text-white text-sm font-semibold inline-flex items-center gap-2 shadow-xs transition-colors cursor-pointer"
              >
                <ShoppingCart className="w-4 h-4" />
                <span>Cart</span>
                <span
                  data-testid="cart-count"
                  className="min-w-5 h-5 px-1.5 rounded-full bg-white text-emerald-800 text-xs font-bold inline-flex items-center justify-center"
                >
                  {totalItems}
                </span>
                {totalItems > 0 && (
                  <span className="hidden lg:inline text-xs text-emerald-100 font-medium">
                    · ₹{subtotal}
                  </span>
                )}
              </button>

              {/* Mobile menu toggle */}
              <button
                type="button"
                aria-label="Toggle navigation menu"
                onClick={() => setMobileMenuOpen((v) => !v)}
                className="md:hidden h-10 w-10 rounded-xl border border-slate-200 text-slate-700 inline-flex items-center justify-center cursor-pointer"
              >
                {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
              </button>
            </div>
          </div>

          {/* Mobile Search Bar */}
          <div className="md:hidden pb-3">
            <SearchBar />
          </div>
        </div>

        {/* Mobile Drawer */}
        {mobileMenuOpen && (
          <div className="md:hidden border-t border-slate-200 bg-white px-4 py-4 space-y-3">
            <div className="flex items-center justify-between text-xs text-slate-600 bg-slate-50 p-2.5 rounded-lg">
              <span className="flex items-center gap-1.5 font-medium">
                <MapPin className="w-4 h-4 text-emerald-700" />
                {selectedLocation.label} ({selectedLocation.eta})
              </span>
            </div>
            <div className="grid grid-cols-2 gap-2">
              <Link
                to="/products"
                onClick={() => setMobileMenuOpen(false)}
                className="px-3 py-2 rounded-lg bg-emerald-50 text-emerald-800 text-sm font-semibold"
              >
                All Products
              </Link>
              {CATEGORIES.map((cat) => (
                <Link
                  key={cat.id}
                  to={`/products?category=${encodeURIComponent(cat.slug)}`}
                  onClick={() => setMobileMenuOpen(false)}
                  className="px-3 py-2 rounded-lg bg-slate-50 text-slate-700 text-sm font-medium"
                >
                  {cat.name}
                </Link>
              ))}
            </div>
            {!user && (
              <button
                type="button"
                onClick={() => {
                  setMobileMenuOpen(false);
                  setLoginModalOpen(true);
                }}
                className="w-full h-10 rounded-xl border border-slate-200 text-sm font-semibold text-slate-800 cursor-pointer"
              >
                Login / Sign Up
              </button>
            )}
          </div>
        )}
      </header>

      {/* UI-Only Login Modal */}
      {loginModalOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="login-modal-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
        >
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl border border-slate-200">
            <div className="flex items-center justify-between mb-4">
              <div>
                <h2 id="login-modal-title" className="text-lg font-bold text-slate-900">
                  Welcome to SmartCart
                </h2>
                <p className="text-xs text-slate-500 mt-0.5">
                  Demo sign-in stored locally in your browser
                </p>
              </div>
              <button
                type="button"
                onClick={() => setLoginModalOpen(false)}
                aria-label="Close login modal"
                className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100 cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleLoginSubmit} className="space-y-4">
              <div>
                <label
                  htmlFor="login-name"
                  className="block text-xs font-semibold text-slate-700 mb-1"
                >
                  Full Name
                </label>
                <input
                  id="login-name"
                  type="text"
                  value={loginName}
                  onChange={(e) => setLoginName(e.target.value)}
                  placeholder="e.g. Aarav Sharma"
                  className="w-full h-10 px-3 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600/20 focus:border-emerald-600"
                />
              </div>
              <div>
                <label
                  htmlFor="login-phone"
                  className="block text-xs font-semibold text-slate-700 mb-1"
                >
                  Mobile Number
                </label>
                <input
                  id="login-phone"
                  type="tel"
                  value={loginPhone}
                  onChange={(e) => setLoginPhone(e.target.value)}
                  placeholder="+91 98765 43210"
                  className="w-full h-10 px-3 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600/20 focus:border-emerald-600"
                />
              </div>
              <button
                type="submit"
                className="w-full h-11 rounded-xl bg-emerald-700 hover:bg-emerald-800 text-white text-sm font-semibold transition-colors cursor-pointer"
              >
                Continue to SmartCart
              </button>
            </form>
          </div>
        </div>
      )}
    </>
  );
}
