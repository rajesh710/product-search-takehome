package com.example.productsearch.api;

import java.util.List;

public record ProductSearchResponse(
        List<ProductDto> items, int page, int size, long total, long totalPages) {
}
