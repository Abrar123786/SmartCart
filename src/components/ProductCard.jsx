import { Link } from 'react-router-dom';
import { Star, Plus, Check } from 'lucide-react';
import { useCart } from '../context/CartContext';

export default function ProductCard({ product }) {
  const { addToCart, getItemQuantity } = useCart();
  const inCartQty = getItemQuantity(product.id);
  const discountPercent =
    product.originalPrice > product.price
      ? Math.round(((product.originalPrice - product.price) / product.originalPrice) * 100)
      : 0;

  return (
    <article
      className="product-card flex flex-col justify-between bg-white rounded-2xl border border-slate-200 overflow-hidden p-3.5"
      data-testid="product-card"
      data-product-id={product.id}
    >
      <div>
        {/* Image & Discount Badge */}
        <Link
          to={`/product/${product.id}`}
          className="relative block rounded-xl bg-slate-50 overflow-hidden aspect-[4/3] mb-3 group"
        >
          {discountPercent > 0 && (
            <span
              data-testid="product-discount"
              className="absolute top-2 left-2 z-10 px-2 py-0.5 rounded-md bg-emerald-700 text-white text-[11px] font-bold tracking-wide"
            >
              {discountPercent}% OFF
            </span>
          )}
          <img
            src={product.image}
            alt={product.name}
            loading="eager"
            className="w-full h-full object-contain p-2 group-hover:scale-105 transition-transform duration-200"
          />
        </Link>

        {/* Brand & Rating Row */}
        <div className="flex items-center justify-between gap-2 mb-1">
          <span
            data-testid="product-brand"
            className="text-[11px] font-semibold uppercase tracking-wider text-slate-500 truncate"
          >
            {product.brand}
          </span>
          <div className="inline-flex items-center gap-1 px-1.5 py-0.5 rounded-md bg-amber-50 border border-amber-200/80 text-xs font-semibold text-amber-800 shrink-0">
            <Star className="w-3 h-3 fill-amber-400 text-amber-500" aria-hidden="true" />
            <span data-testid="product-rating">{product.rating.toFixed(1)}</span>
          </div>
        </div>

        {/* Name */}
        <Link to={`/product/${product.id}`} className="block group">
          <h3
            data-testid="product-name"
            className="text-sm font-bold text-slate-900 group-hover:text-emerald-700 transition-colors line-clamp-2 min-h-[2.5rem] leading-snug"
          >
            {product.name}
          </h3>
        </Link>

        {/* Weight */}
        <p data-testid="product-weight" className="text-xs text-slate-500 mt-1">
          {product.weight}
        </p>
      </div>

      {/* Price + Add to Cart */}
      <div className="pt-3 mt-3 border-t border-slate-100 flex items-center justify-between gap-2">
        <div className="flex items-baseline gap-1.5">
          <span
            data-testid="product-price"
            className="text-base font-extrabold text-slate-900"
          >
            ₹{product.price}
          </span>
          {product.originalPrice > product.price && (
            <span
              data-testid="product-original-price"
              className="text-xs text-slate-400 line-through"
            >
              ₹{product.originalPrice}
            </span>
          )}
        </div>

        <button
          type="button"
          data-testid="add-to-cart"
          data-product-id={product.id}
          onClick={() => addToCart(product, 1)}
          className={`h-9 px-3 rounded-xl text-xs font-bold inline-flex items-center gap-1 transition-colors cursor-pointer shrink-0 ${
            inCartQty > 0
              ? 'bg-emerald-700 text-white hover:bg-emerald-800'
              : 'bg-emerald-50 text-emerald-800 border border-emerald-600/30 hover:bg-emerald-700 hover:text-white'
          }`}
        >
          {inCartQty > 0 ? (
            <>
              <Check className="w-3.5 h-3.5" aria-hidden="true" />
              <span>Add ({inCartQty})</span>
            </>
          ) : (
            <>
              <Plus className="w-3.5 h-3.5" aria-hidden="true" />
              <span>Add to Cart</span>
            </>
          )}
        </button>
      </div>
    </article>
  );
}
