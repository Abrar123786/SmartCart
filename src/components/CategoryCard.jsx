import { Link } from 'react-router-dom';
import {
  Apple,
  Milk,
  Wheat,
  Cookie,
  Coffee,
  Sparkles,
  Home,
} from 'lucide-react';

const ICON_MAP = {
  Apple,
  Milk,
  Wheat,
  Cookie,
  Coffee,
  Sparkles,
  Home,
};

export default function CategoryCard({ category }) {
  const Icon = ICON_MAP[category.iconName] || Apple;

  return (
    <Link
      to={`/products?category=${encodeURIComponent(category.slug)}`}
      data-testid="category-card"
      data-category={category.slug}
      className="group flex flex-col items-center text-center p-4 rounded-2xl bg-white border border-slate-200 hover:border-emerald-500 hover:shadow-md transition-all"
    >
      <div
        className={`w-16 h-16 rounded-2xl ${category.accentBg} border ${category.accentBorder} flex items-center justify-center mb-3 group-hover:scale-105 transition-transform`}
      >
        <Icon className={`w-7 h-7 ${category.accentText}`} />
      </div>
      <h3 className="text-sm font-bold text-slate-900 group-hover:text-emerald-700 transition-colors leading-snug">
        {category.name}
      </h3>
      <p className="text-xs text-slate-500 mt-1 line-clamp-1">{category.tagline}</p>
    </Link>
  );
}
