import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Clock, ShieldCheck, Sparkles, Tag, Truck } from 'lucide-react';
import CategoryCard from '../components/CategoryCard';
import ProductCard from '../components/ProductCard';
import { CATEGORIES } from '../data/categories';
import { PRODUCTS } from '../data/products';

export default function Home() {
  const featuredProducts = useMemo(
    () => PRODUCTS.filter((p) => p.featured).slice(0, 8),
    []
  );

  const bestDeals = useMemo(() => {
    return [...PRODUCTS]
      .sort((a, b) => {
        const discA = (a.originalPrice - a.price) / a.originalPrice;
        const discB = (b.originalPrice - b.price) / b.originalPrice;
        return discB - discA;
      })
      .slice(0, 4);
  }, []);

  const bestRated = useMemo(() => {
    return [...PRODUCTS]
      .sort((a, b) => {
        if (b.rating !== a.rating) return b.rating - a.rating;
        return b.reviewCount - a.reviewCount;
      })
      .slice(0, 4);
  }, []);

  return (
    <div className="pb-8">
      {/* Hero Section */}
      <section className="bg-gradient-to-b from-emerald-50/80 to-slate-50 border-b border-slate-200/80">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-12 lg:py-14">
          <div className="bg-white rounded-3xl border border-emerald-100 shadow-sm overflow-hidden grid grid-cols-1 lg:grid-cols-12 items-center">
            <div className="lg:col-span-7 p-6 sm:p-10 lg:p-12">
              <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold mb-5">
                <Sparkles className="w-3.5 h-3.5 text-emerald-700" />
                <span>Express Grocery Delivery · Freshness Guaranteed</span>
              </div>

              <h1 className="font-display text-3xl sm:text-4xl lg:text-5xl font-extrabold tracking-tight text-slate-900 leading-[1.12]">
                Your Smart Way to Shop.
              </h1>

              <p className="mt-4 text-base sm:text-lg text-slate-600 max-w-xl leading-relaxed">
                Compare everyday prices, check verified shopper ratings, and stock up on
                farm-fresh produce, dairy, pantry staples, and household essentials—delivered
                straight to your doorstep.
              </p>

              <div className="mt-7 flex flex-wrap items-center gap-3">
                <Link
                  to="/products"
                  data-testid="shop-now-button"
                  className="h-12 px-6 rounded-xl bg-emerald-700 hover:bg-emerald-800 text-white text-sm font-bold inline-flex items-center gap-2 shadow-sm transition-colors"
                >
                  <span>Shop Now</span>
                  <ArrowRight className="w-4 h-4" />
                </Link>
                <Link
                  to="/products?sort=discount-desc"
                  className="h-12 px-5 rounded-xl bg-slate-100 hover:bg-slate-200 text-slate-800 text-sm font-semibold inline-flex items-center gap-2 transition-colors"
                >
                  <Tag className="w-4 h-4 text-emerald-700" />
                  <span>Explore Best Deals</span>
                </Link>
              </div>

              <div className="mt-8 pt-6 border-t border-slate-100 grid grid-cols-1 sm:grid-cols-3 gap-4 text-xs text-slate-600">
                <div className="flex items-center gap-2.5">
                  <div className="w-8 h-8 rounded-lg bg-emerald-50 text-emerald-700 flex items-center justify-center shrink-0">
                    <Clock className="w-4 h-4" />
                  </div>
                  <div>
                    <div className="font-bold text-slate-900">12-Min Express</div>
                    <div>Quick local dispatch</div>
                  </div>
                </div>
                <div className="flex items-center gap-2.5">
                  <div className="w-8 h-8 rounded-lg bg-emerald-50 text-emerald-700 flex items-center justify-center shrink-0">
                    <ShieldCheck className="w-4 h-4" />
                  </div>
                  <div>
                    <div className="font-bold text-slate-900">Top-Rated Brands</div>
                    <div>100% genuine products</div>
                  </div>
                </div>
                <div className="flex items-center gap-2.5">
                  <div className="w-8 h-8 rounded-lg bg-emerald-50 text-emerald-700 flex items-center justify-center shrink-0">
                    <Truck className="w-4 h-4" />
                  </div>
                  <div>
                    <div className="font-bold text-slate-900">Free Delivery</div>
                    <div>On orders ₹499 &amp; above</div>
                  </div>
                </div>
              </div>
            </div>

            <div className="lg:col-span-5 bg-emerald-50/50 p-6 sm:p-8 flex items-center justify-center h-full">
              <img
                src="/images/hero-groceries.svg"
                alt="Fresh groceries basket with fruits, vegetables, bread, and milk"
                className="w-full max-w-md h-auto rounded-2xl shadow-xs"
              />
            </div>
          </div>
        </div>
      </section>

      {/* Shop by Category */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 mt-12">
        <div className="flex items-end justify-between mb-6">
          <div>
            <h2 className="font-display text-2xl font-extrabold text-slate-900">
              Shop by Category
            </h2>
            <p className="text-sm text-slate-500 mt-1">
              Browse daily essentials across 7 curated grocery aisles
            </p>
          </div>
          <Link
            to="/products"
            className="text-sm font-semibold text-emerald-700 hover:text-emerald-800 inline-flex items-center gap-1"
          >
            <span>All Products</span>
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-7 gap-3.5">
          {CATEGORIES.map((category) => (
            <CategoryCard key={category.id} category={category} />
          ))}
        </div>
      </section>

      {/* Featured Products */}
      <section
        data-testid="featured-section"
        className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 mt-14"
      >
        <div className="flex items-end justify-between mb-6">
          <div>
            <h2 className="font-display text-2xl font-extrabold text-slate-900">
              Featured Groceries
            </h2>
            <p className="text-sm text-slate-500 mt-1">
              Everyday favorites trusted by thousands of households
            </p>
          </div>
          <Link
            to="/products"
            className="text-sm font-semibold text-emerald-700 hover:text-emerald-800 inline-flex items-center gap-1"
          >
            <span>View All</span>
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {featuredProducts.map((product) => (
            <ProductCard key={product.id} product={product} />
          ))}
        </div>
      </section>

      {/* Best Deals */}
      <section
        data-testid="best-deals-section"
        className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 mt-14"
      >
        <div className="rounded-3xl bg-emerald-50/70 border border-emerald-100 p-5 sm:p-8">
          <div className="flex items-end justify-between mb-6">
            <div>
              <span className="inline-block text-xs font-bold uppercase tracking-wider text-emerald-700 mb-1">
                Save More Today
              </span>
              <h2 className="font-display text-2xl font-extrabold text-slate-900">
                Best Deals &amp; Price Drops
              </h2>
            </div>
            <Link
              to="/products?sort=discount-desc"
              className="text-sm font-semibold text-emerald-700 hover:text-emerald-800 inline-flex items-center gap-1"
            >
              <span>See All Deals</span>
              <ArrowRight className="w-4 h-4" />
            </Link>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            {bestDeals.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
        </div>
      </section>

      {/* Best Rated Products */}
      <section
        data-testid="best-rated-section"
        className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 mt-14"
      >
        <div className="flex items-end justify-between mb-6">
          <div>
            <span className="inline-block text-xs font-bold uppercase tracking-wider text-amber-600 mb-1">
              Customer Favorites
            </span>
            <h2 className="font-display text-2xl font-extrabold text-slate-900">
              Best Rated Products
            </h2>
          </div>
          <Link
            to="/products?sort=rating-desc"
            className="text-sm font-semibold text-emerald-700 hover:text-emerald-800 inline-flex items-center gap-1"
          >
            <span>Top Rated</span>
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {bestRated.map((product) => (
            <ProductCard key={product.id} product={product} />
          ))}
        </div>
      </section>
    </div>
  );
}
