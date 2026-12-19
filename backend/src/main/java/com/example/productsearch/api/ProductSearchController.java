package com.example.productsearch.api;

import com.example.productsearch.search.ProductSearchService;
import com.example.productsearch.search.SearchRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Transport only: parameters in, validated request to the service, DTO out. */
@RestController
@RequestMapping("/api/products")
public class ProductSearchController {

    private final ProductSearchService service;

    public ProductSearchController(ProductSearchService service) {
        this.service = service;
    }

    @GetMapping("/search")
    public ProductSearchResponse search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size) {
        return service.search(SearchRequest.of(q, category, page, size));
    }
}
