package com.example.productsearch.search;

import com.example.productsearch.api.ProductDto;
import com.example.productsearch.api.ProductSearchResponse;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ProductSearchService {

    private final ProductSearchStore store;

    public ProductSearchService(ProductSearchStore store) {
        this.store = store;
    }

    public ProductSearchResponse search(SearchRequest request) {
        long total = store.count(request);

        // A valid page past the end returns no items but keeps the real total.
        // Skipping the find also avoids a pointless deep skip in the database.
        List<ProductDto> items = request.offset() < total
                ? store.findPage(request).stream().map(ProductDto::from).toList()
                : List.of();

        long totalPages = (total + request.size() - 1) / request.size(); // 0 when total == 0
        return new ProductSearchResponse(items, request.page(), request.size(), total, totalPages);
    }
}
