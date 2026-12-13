import { useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  CheckCircle2,
  Minus,
  Plus,
  ShieldCheck,
  ShoppingCart,
  Star,
  Truck,
} from 'lucide-react';
import ProductCard from '../components/ProductCard';
import { PRODUCTS } from '../data/products';
import { useCart } from '../context/CartContext';

export default function ProductDetails() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { addToCart, getItemQuantity } = useCart();

  const product = useMemo(() => PRODUCTS.find((p) => p.id === id), [id]);
  const [quantity, setQuantity] = useState(1);
  const [addedFeedback, setAddedFeedback] = useState(false);

  const relatedProducts = useMemo(() => {
    if (!product) return [];
    return PRODUCTS.filter((p) => p.category === product.category && p.id !== product.id).slice(
      0,
      4
    );
  }, [product]);

  if (!product) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-16 text-center">
        <h1 className="text-2xl font-extrabold text-slate-900">Product Not Found</h1>
        <p className="text-sm text-slate-500 mt-2 mb-6">
          The product you are looking for is unavailable or has been moved.
        </p>
        <Link
          to="/products"
          className="inline-flex items-center gap-2 h-11 px-5 rounded-xl bg-emerald-700 text-white text-sm font-semibold"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>Browse All Products</span>
        </Link>
      </div>
    );
  }

  const inCartQty = getItemQuantity(product.id);
  const discountPercent =
    product.originalPrice > product.price
      ? Math.round(((product.originalPrice - product.price) / product.originalPrice) * 100)
      : 0;
  const savings = Math.max(0, product.originalPrice - product.price);

  const handleAddToCart = () => {
    addToCart(product, quantity);
    setAddedFeedback(true);
    setTimeout(() => setAddedFeedback(false), 1800);
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Breadcrumb */}
      <nav aria-label="Breadcrumb" className="text-xs text-slate-500 mb-6 flex items-center gap-2">
        <Link to="/" className="hover:text-emerald-700">
          Home
        </Link>
        <span>/</span>
        <Link
          to={`/products?category=${encodeURIComponent(product.category)}`}
          className="hover:text-emerald-700"
        >
          {product.category}
        </Link>
        <span>/</span>
        <span className="text-slate-800 font-semibold truncate">{product.name}</span>
      </nav>

      {/* Main Details Card */}
      <div
        data-testid="product-details"
        data-product-id={product.id}
        className="bg-white rounded-3xl border border-slate-200 p-6 sm:p-8 lg:p-10 grid grid-cols-1 lg:grid-cols-12 gap-8 lg:gap-12 items-start"
      >
        {/* Left: Product Image */}
        <div className="lg:col-span-5 bg-slate-50 rounded-2xl border border-slate-100 p-6 sm:p-8 relative flex items-center justify-center aspect-square">
          {discountPercent > 0 && (
            <span
              data-testid="product-discount"
              className="absolute top-4 left-4 px-3 py-1 rounded-lg bg-emerald-700 text-white text-xs font-bold"
            >
              {discountPercent}% OFF
            </span>
          )}
          <img
            src={product.image}
            alt={product.name}
            className="w-full h-full object-contain max-h-80"
          />
        </div>

        {/* Right: Info & Controls */}
        <div className="lg:col-span-7 flex flex-col">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span
              data-testid="product-brand"
              className="text-xs font-bold uppercase tracking-wider text-emerald-700 bg-emerald-50 px-2.5 py-1 rounded-md"
            >
              {product.brand}
            </span>
            <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-amber-50 border border-amber-200 text-sm font-bold text-amber-800">
              <Star className="w-4 h-4 fill-amber-400 text-amber-500" aria-hidden="true" />
              <span data-testid="product-rating">{product.rating.toFixed(1)}</span>
              <span className="text-xs font-medium text-slate-500">
                ({product.reviewCount.toLocaleString()} reviews)
              </span>
            </div>
          </div>

          <h1
            data-testid="product-name"
            className="font-display text-2xl sm:text-3xl font-extrabold text-slate-900 mt-3"
          >
            {product.name}
          </h1>

          <p className="text-sm text-slate-500 mt-1">
            Pack Size:{' '}
            <span data-testid="product-weight" className="font-semibold text-slate-800">
              {product.weight}
            </span>
          </p>

          {/* Price Block */}
          <div className="mt-5 p-4 rounded-2xl bg-slate-50 border border-slate-200/80 flex flex-wrap items-baseline gap-3">
            <span
              data-testid="product-price"
              className="text-3xl font-extrabold text-slate-900"
            >
              ₹{product.price}
            </span>
            {product.originalPrice > product.price && (
              <>
                <span
                  data-testid="product-original-price"
                  className="text-base text-slate-400 line-through"
                >
                  ₹{product.originalPrice}
                </span>
                <span className="text-xs font-bold text-emerald-700 bg-emerald-100 px-2 py-0.5 rounded-md">
                  You save ₹{savings}
                </span>
              </>
            )}
            <span className="text-xs text-slate-400 ml-auto">(Inclusive of all taxes)</span>
          </div>

          {/* Description */}
          <div className="mt-5">
            <h2 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-1.5">
              About this item
            </h2>
            <p
              data-testid="product-description"
              className="text-sm text-slate-700 leading-relaxed"
            >
              {product.description}
            </p>
          </div>

          {/* Stock Info */}
          <div className="mt-4 flex items-center gap-2 text-sm">
            <CheckCircle2 className="w-4 h-4 text-emerald-700" />
            <span data-testid="product-stock" className="font-semibold text-emerald-800">
              In Stock ({product.stock} units available)
            </span>
            {inCartQty > 0 && (
              <span className="text-xs text-slate-500 ml-2">
                · Already in cart: <strong>{inCartQty}</strong>
              </span>
            )}
          </div>

          {/* Quantity Selector + Add to Cart */}
          <div className="mt-6 pt-6 border-t border-slate-200 flex flex-wrap items-center gap-4">
            <div
              data-testid="quantity-selector"
              className="inline-flex items-center rounded-xl border border-slate-200 bg-white h-12"
            >
              <button
                type="button"
                data-testid="decrease-quantity"
                aria-label="Decrease quantity"
                onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                className="w-11 h-full flex items-center justify-center text-slate-700 hover:bg-slate-100 rounded-l-xl cursor-pointer"
              >
                <Minus className="w-4 h-4" />
              </button>
              <span
                data-testid="quantity-value"
                className="w-12 text-center text-sm font-bold text-slate-900"
              >
                {quantity}
              </span>
              <button
                type="button"
                data-testid="increase-quantity"
                aria-label="Increase quantity"
                onClick={() => setQuantity((q) => Math.min(product.stock, q + 1))}
                className="w-11 h-full flex items-center justify-center text-slate-700 hover:bg-slate-100 rounded-r-xl cursor-pointer"
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>

            <button
              type="button"
              data-testid="add-to-cart"
              data-product-id={product.id}
              onClick={handleAddToCart}
              className="flex-1 min-w-44 h-12 px-6 rounded-xl bg-emerald-700 hover:bg-emerald-800 text-white text-sm font-bold inline-flex items-center justify-center gap-2 shadow-sm transition-colors cursor-pointer"
            >
              <ShoppingCart className="w-4 h-4" />
              <span>{addedFeedback ? 'Added to Cart!' : 'Add to Cart'}</span>
            </button>

            <button
              type="button"
              onClick={() => navigate('/cart')}
              className="h-12 px-5 rounded-xl border border-slate-200 hover:bg-slate-50 text-sm font-semibold text-slate-800 cursor-pointer"
            >
              View Cart
            </button>
          </div>

          {/* Assurance Strip */}
          <div className="mt-6 grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs text-slate-600">
            <div className="flex items-center gap-2.5 p-3 rounded-xl bg-slate-50">
              <Truck className="w-4 h-4 text-emerald-700 shrink-0" />
              <span>Express delivery in 12–15 mins</span>
            </div>
            <div className="flex items-center gap-2.5 p-3 rounded-xl bg-slate-50">
              <ShieldCheck className="w-4 h-4 text-emerald-700 shrink-0" />
              <span>Easy replacement on damaged items</span>
            </div>
          </div>
        </div>
      </div>

      {/* Related Products */}
      {relatedProducts.length > 0 && (
        <section className="mt-14">
          <div className="flex items-center justify-between mb-6">
            <h2 className="font-display text-xl sm:text-2xl font-extrabold text-slate-900">
              Related in {product.category}
            </h2>
            <Link
              to={`/products?category=${encodeURIComponent(product.category)}`}
              className="text-sm font-semibold text-emerald-700 hover:text-emerald-800"
            >
              View More
            </Link>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            {relatedProducts.map((item) => (
              <ProductCard key={item.id} product={item} />
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
