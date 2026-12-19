package com.example.productsearch.search;

/**
 * Read-only projection of the public product fields. Internal fields such as
 * {@code nameKey} and {@code active} are deliberately not part of it.
 */
public record ProductView(String id, String name, Category category, int priceCents) {
}
