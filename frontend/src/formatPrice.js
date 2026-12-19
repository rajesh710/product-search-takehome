const usd = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });

/** Formats integer USD cents as a display price, e.g. 10000 -> "$100.00". */
export function formatPrice(cents) {
  return usd.format(cents / 100);
}
