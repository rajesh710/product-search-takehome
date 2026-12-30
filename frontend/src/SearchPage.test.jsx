import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import SearchPage, { DEBOUNCE_MS } from './SearchPage.jsx';

// ---- helpers

const drill = { id: 'FIX-001', name: 'Alpha Drill', category: 'TOOLS', priceCents: 10000 };

function ok(body) {
  return Promise.resolve({ ok: true, status: 200, json: () => Promise.resolve(body) });
}

function result(items, { total = items.length, totalPages = Math.ceil(total / 20), page = 0 } = {}) {
  return { items, page, size: 20, total, totalPages };
}

function deferred() {
  let resolve;
  const promise = new Promise((r) => {
    resolve = r;
  });
  return { promise, resolve };
}

const lastUrl = () => new URL(fetch.mock.calls.at(-1)[0], 'http://localhost');

beforeEach(() => {
  vi.stubGlobal('fetch', vi.fn());
});

afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
});

// ---- tests with real timers

describe('SearchPage', () => {
  it('loads the first page on mount and shows prices in USD', async () => {
    fetch.mockReturnValue(ok(result([drill], { total: 1 })));

    render(<SearchPage />);

    expect(await screen.findByText('Alpha Drill')).toBeInTheDocument();
    expect(screen.getByText('$100.00')).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveTextContent('1 product found');
    expect(lastUrl().searchParams.get('page')).toBe('0');
    expect(lastUrl().searchParams.has('q')).toBe(false);
  });

  it('pages forward and returns to the first page when the category changes', async () => {
    fetch.mockImplementation((url) => {
      const params = new URL(url, 'http://localhost').searchParams;
      const page = Number(params.get('page'));
      const item = { id: `P${page}`, name: `Page ${page + 1} item`, category: 'TOOLS', priceCents: 100 };
      return ok(result([item], { total: 41, totalPages: 3, page }));
    });

    render(<SearchPage />);

    expect(await screen.findByText('Page 1 item')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Previous' })).toBeDisabled();

    fireEvent.click(screen.getByRole('button', { name: 'Next' }));
    expect(await screen.findByText('Page 2 item')).toBeInTheDocument();
    expect(lastUrl().searchParams.get('page')).toBe('1');
    expect(screen.getByText('Page 2 of 3')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Category'), { target: { value: 'TOOLS' } });
    expect(await screen.findByText('Page 1 item')).toBeInTheDocument();
    expect(lastUrl().searchParams.get('category')).toBe('TOOLS');
    expect(lastUrl().searchParams.get('page')).toBe('0');
    expect(screen.getByText('Page 1 of 3')).toBeInTheDocument();
  });

  it('disables Next on the last page', async () => {
    fetch.mockReturnValue(ok(result([drill], { total: 1 })));

    render(<SearchPage />);

    await screen.findByText('Alpha Drill');
    expect(screen.getByRole('button', { name: 'Next' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Previous' })).toBeDisabled();
  });

  it('shows an empty state and no pagination when nothing matches', async () => {
    fetch.mockReturnValue(ok(result([], { total: 0 })));

    render(<SearchPage />);

    expect(await screen.findByText('No products match your search.')).toBeInTheDocument();
    expect(screen.queryByRole('navigation', { name: 'Pagination' })).not.toBeInTheDocument();
  });

  it('shows an error message and recovers when the user tries again', async () => {
    fetch
      .mockRejectedValueOnce(new TypeError('Failed to fetch'))
      .mockReturnValueOnce(ok(result([drill], { total: 1 })));

    render(<SearchPage />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not reach the server');

    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(await screen.findByText('Alpha Drill')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });
});

// ---- tests with fake timers (debounce and stale responses)

describe('SearchPage typing behaviour', () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  const advance = (ms) =>
    act(async () => {
      await vi.advanceTimersByTimeAsync(ms);
    });

  it('sends a single request after typing stops, not one per keystroke', async () => {
    fetch.mockImplementation(() => ok(result([drill], { total: 1 })));

    render(<SearchPage />);
    await advance(0);
    expect(fetch).toHaveBeenCalledTimes(1); // initial load

    const input = screen.getByLabelText('Product name starts with');
    for (const value of ['a', 'al', 'alp']) {
      fireEvent.change(input, { target: { value } });
      await advance(100);
    }
    expect(fetch).toHaveBeenCalledTimes(1);

    await advance(DEBOUNCE_MS);
    expect(fetch).toHaveBeenCalledTimes(2);
    expect(lastUrl().searchParams.get('q')).toBe('alp');
    expect(lastUrl().searchParams.get('page')).toBe('0');
  });

  it('does not let an older, slower response overwrite a newer one', async () => {
    const slow = deferred();
    const fresh = { id: 'F', name: 'Fresh Result', category: 'TOOLS', priceCents: 100 };
    const stale = { id: 'S', name: 'Stale Result', category: 'TOOLS', priceCents: 100 };
    fetch
      .mockReturnValueOnce(ok(result([drill], { total: 1 }))) // initial load
      .mockReturnValueOnce(slow.promise) // q=a, will answer late
      .mockReturnValueOnce(ok(result([fresh], { total: 1 }))); // q=ab, answers immediately

    render(<SearchPage />);
    await advance(0);

    const input = screen.getByLabelText('Product name starts with');
    fireEvent.change(input, { target: { value: 'a' } });
    await advance(DEBOUNCE_MS);
    fireEvent.change(input, { target: { value: 'ab' } });
    await advance(DEBOUNCE_MS);
    expect(screen.getByText('Fresh Result')).toBeInTheDocument();

    slow.resolve({ ok: true, status: 200, json: () => Promise.resolve(result([stale], { total: 1 })) });
    await advance(0);

    expect(screen.getByText('Fresh Result')).toBeInTheDocument();
    expect(screen.queryByText('Stale Result')).not.toBeInTheDocument();
  });
});
