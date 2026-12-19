import { useEffect, useState } from 'react';
import { searchProducts } from './api.js';
import { formatPrice } from './formatPrice.js';
import { useDebouncedValue } from './useDebouncedValue.js';

export const DEBOUNCE_MS = 300;
const PAGE_SIZE = 20;
const CATEGORIES = [
  { value: '', label: 'All categories' },
  { value: 'TOOLS', label: 'Tools' },
  { value: 'OFFICE', label: 'Office' },
  { value: 'ELECTRONICS', label: 'Electronics' },
];

export default function SearchPage() {
  const [text, setText] = useState('');
  const [category, setCategory] = useState('');
  const [attempt, setAttempt] = useState(0); // bumped by "Try again"
  const query = useDebouncedValue(text.trim(), DEBOUNCE_MS);

  // A page number belongs to the (query, category) it was chosen for. When either changes,
  // the stored key no longer matches and the page falls back to 0 with no extra request.
  const searchKey = JSON.stringify([query, category]);
  const [pageChoice, setPageChoice] = useState({ key: searchKey, page: 0 });
  const page = pageChoice.key === searchKey ? pageChoice.page : 0;

  const [state, setState] = useState({ status: 'loading', data: null, error: null });

  useEffect(() => {
    // `cancelled` + abort guarantee that a slow, older response can never overwrite the
    // results (or the loading state) of a newer request.
    let cancelled = false;
    const controller = new AbortController();

    setState((previous) => ({ status: 'loading', data: previous.data, error: null }));
    searchProducts({ q: query, category, page, size: PAGE_SIZE }, controller.signal)
      .then((data) => {
        if (!cancelled) setState({ status: 'success', data, error: null });
      })
      .catch((error) => {
        if (cancelled || error.name === 'AbortError') return;
        setState({ status: 'error', data: null, error });
      });

    return () => {
      cancelled = true;
      controller.abort();
    };
  }, [query, category, page, attempt]);

  const { status, data, error } = state;
  const items = data ? data.items : [];
  const isLoading = status === 'loading';

  let liveMessage = '';
  if (isLoading) liveMessage = 'Searching…';
  else if (status === 'success') {
    liveMessage = data.total === 1 ? '1 product found' : `${data.total} products found`;
  }

  return (
    <main className="container py-4" style={{ maxWidth: 960 }}>
      <h1 className="h3 mb-4">Product search</h1>

      <form className="row g-3 mb-3" role="search" onSubmit={(event) => event.preventDefault()}>
        <div className="col-12 col-md-8">
          <label htmlFor="product-query" className="form-label">
            Product name starts with
          </label>
          <input
            id="product-query"
            type="search"
            className="form-control"
            value={text}
            maxLength={80}
            autoComplete="off"
            onChange={(event) => setText(event.target.value)}
          />
        </div>
        <div className="col-12 col-md-4">
          <label htmlFor="product-category" className="form-label">
            Category
          </label>
          <select
            id="product-category"
            className="form-select"
            value={category}
            onChange={(event) => setCategory(event.target.value)}
          >
            {CATEGORIES.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </div>
      </form>

      <div role="status" aria-live="polite" className="text-secondary mb-2" style={{ minHeight: '1.5em' }}>
        {liveMessage}
      </div>

      {status === 'error' && (
        <div role="alert" className="alert alert-danger d-flex justify-content-between align-items-center">
          <span>{error.message}</span>
          <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => setAttempt((n) => n + 1)}>
            Try again
          </button>
        </div>
      )}

      {data && (
        <>
          {items.length === 0 ? (
            <p className="text-secondary">
              {data.total === 0 ? 'No products match your search.' : 'No products on this page.'}
            </p>
          ) : (
            <div className="table-responsive" aria-busy={isLoading} style={{ opacity: isLoading ? 0.5 : 1 }}>
              <table className="table table-hover align-middle">
                <thead>
                  <tr>
                    <th scope="col">Name</th>
                    <th scope="col">Category</th>
                    <th scope="col" className="text-end">
                      Price
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {items.map((item) => (
                    <tr key={item.id}>
                      <td>{item.name}</td>
                      <td>{item.category}</td>
                      <td className="text-end">{formatPrice(item.priceCents)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {data.totalPages > 0 && (
            <nav aria-label="Pagination" className="d-flex align-items-center justify-content-between">
              <button
                type="button"
                className="btn btn-outline-secondary"
                disabled={page === 0}
                onClick={() => setPageChoice({ key: searchKey, page: page - 1 })}
              >
                Previous
              </button>
              <span>
                Page {page + 1} of {data.totalPages}
              </span>
              <button
                type="button"
                className="btn btn-outline-secondary"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPageChoice({ key: searchKey, page: page + 1 })}
              >
                Next
              </button>
            </nav>
          )}
        </>
      )}

      {isLoading && !data && (
        <div className="d-flex align-items-center gap-2 text-secondary">
          <div className="spinner-border spinner-border-sm" aria-hidden="true" />
          <span>Loading products…</span>
        </div>
      )}
    </main>
  );
}
