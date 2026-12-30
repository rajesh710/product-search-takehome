import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError, searchProducts } from './api.js';

beforeEach(() => {
  vi.stubGlobal('fetch', vi.fn());
});

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('searchProducts', () => {
  it('omits empty q and category so server defaults apply', async () => {
    fetch.mockResolvedValue({ ok: true, status: 200, json: async () => ({ items: [] }) });

    await searchProducts({ q: '', category: '', page: 0, size: 20 });

    expect(fetch.mock.calls[0][0]).toBe('/api/products/search?page=0&size=20');
  });

  it('URL-encodes the query so characters like + are sent literally', async () => {
    fetch.mockResolvedValue({ ok: true, status: 200, json: async () => ({ items: [] }) });

    await searchProducts({ q: 'A+B', category: 'TOOLS', page: 2, size: 20 });

    expect(fetch.mock.calls[0][0]).toBe('/api/products/search?q=A%2BB&category=TOOLS&page=2&size=20');
  });

  it('passes the abort signal to fetch', async () => {
    fetch.mockResolvedValue({ ok: true, status: 200, json: async () => ({ items: [] }) });
    const controller = new AbortController();

    await searchProducts({ q: '', category: '', page: 0, size: 20 }, controller.signal);

    expect(fetch.mock.calls[0][1]).toEqual({ signal: controller.signal });
  });

  it('surfaces the server message for a 400 response', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({ error: 'size must be between 1 and 100' }),
    });

    await expect(searchProducts({ q: '', category: '', page: 0, size: 500 })).rejects.toMatchObject({
      name: 'ApiError',
      status: 400,
      message: 'size must be between 1 and 100',
    });
  });

  it('uses a generic message for server errors', async () => {
    fetch.mockResolvedValue({ ok: false, status: 503, json: async () => ({}) });

    await expect(searchProducts({ q: '', category: '', page: 0, size: 20 })).rejects.toBeInstanceOf(ApiError);
  });

  it('turns a network failure into a friendly ApiError', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(searchProducts({ q: '', category: '', page: 0, size: 20 })).rejects.toMatchObject({
      status: 0,
      message: expect.stringContaining('Could not reach the server'),
    });
  });

  it('rethrows an abort untouched so callers can ignore it', async () => {
    const abort = new DOMException('Aborted', 'AbortError');
    fetch.mockRejectedValue(abort);

    await expect(searchProducts({ q: '', category: '', page: 0, size: 20 })).rejects.toBe(abort);
  });
});
