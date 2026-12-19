import { describe, expect, it } from 'vitest';
import { formatPrice } from './formatPrice.js';

describe('formatPrice', () => {
  it('formats integer cents as USD', () => {
    expect(formatPrice(10000)).toBe('$100.00');
    expect(formatPrice(450)).toBe('$4.50');
    expect(formatPrice(199)).toBe('$1.99');
    expect(formatPrice(123456)).toBe('$1,234.56');
  });
});
