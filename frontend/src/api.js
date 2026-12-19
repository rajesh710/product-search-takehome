export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

/**
 * Calls GET /api/products/search. Empty q/category are omitted so the server defaults apply.
 * Pass an AbortSignal to cancel a request that is no longer wanted.
 */
export async function searchProducts({ q, category, page, size }, signal) {
  const params = new URLSearchParams();
  if (q) params.set('q', q);
  if (category) params.set('category', category);
  params.set('page', String(page));
  params.set('size', String(size));

  let response;
  try {
    response = await fetch(`/api/products/search?${params}`, { signal });
  } catch (error) {
    if (error.name === 'AbortError') throw error;
    throw new ApiError('Could not reach the server. Check your connection and try again.', 0);
  }

  if (!response.ok) {
    let message = `Search failed (HTTP ${response.status}). Please try again.`;
    if (response.status === 400) {
      try {
        const body = await response.json();
        if (body && body.error) message = body.error;
      } catch {
        // keep the generic message
      }
    }
    throw new ApiError(message, response.status);
  }

  return response.json();
}
