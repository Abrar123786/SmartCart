import { useEffect, useState } from 'react';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { Search, X } from 'lucide-react';

export default function SearchBar({ className = '' }) {
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const urlQuery = searchParams.get('q') || '';
  const [query, setQuery] = useState(urlQuery);

  useEffect(() => {
    if (location.pathname === '/products') {
      setQuery(urlQuery);
    }
  }, [location.pathname, urlQuery]);

  const handleSubmit = (e) => {
    e.preventDefault();
    const trimmed = query.trim();
    const params = new URLSearchParams(location.pathname === '/products' ? searchParams : {});
    if (trimmed) {
      params.set('q', trimmed);
    } else {
      params.delete('q');
    }
    const qs = params.toString();
    navigate(qs ? `/products?${qs}` : '/products');
  };

  const handleClear = () => {
    setQuery('');
    if (location.pathname === '/products') {
      const params = new URLSearchParams(searchParams);
      params.delete('q');
      const qs = params.toString();
      navigate(qs ? `/products?${qs}` : '/products');
    }
  };

  return (
    <form
      onSubmit={handleSubmit}
      role="search"
      aria-label="Search groceries"
      className={`relative flex items-center w-full ${className}`}
    >
      <Search
        className="w-4 h-4 text-slate-400 absolute left-3.5 pointer-events-none"
        aria-hidden="true"
      />
      <input
        id="search-input"
        data-testid="search-input"
        type="text"
        value={query}
        onChange={(e) => setQuery(e.target.value)}
        placeholder="Search for atta, milk, apples, detergent..."
        aria-label="Search grocery products"
        className="w-full h-11 pl-10 pr-24 rounded-xl border border-slate-200 bg-slate-50 text-sm text-slate-900 placeholder:text-slate-400 focus:bg-white focus:outline-none focus:ring-2 focus:ring-emerald-600/20 focus:border-emerald-600 transition-colors"
      />
      {query && (
        <button
          type="button"
          onClick={handleClear}
          data-testid="clear-search"
          aria-label="Clear search"
          className="absolute right-20 p-1 text-slate-400 hover:text-slate-700 rounded-md cursor-pointer"
        >
          <X className="w-4 h-4" />
        </button>
      )}
      <button
        type="submit"
        id="search-submit"
        data-testid="search-submit"
        className="absolute right-1.5 h-8 px-3.5 rounded-lg bg-emerald-700 hover:bg-emerald-800 text-white text-xs font-semibold transition-colors cursor-pointer"
      >
        Search
      </button>
    </form>
  );
}
