package com.example.productsearch.api;

import com.example.productsearch.search.Category;
import com.example.productsearch.search.ProductView;

/** Public shape of a product in API responses. */
public record ProductDto(String id, String name, Category category, int priceCents) {

    public static ProductDto from(ProductView view) {
        return new ProductDto(view.id(), view.name(), view.category(), view.priceCents());
    }
}
