package com.example.productsearch.search;

import java.util.List;

/** Data access port for product search. The only implementation talks to MongoDB. */
public interface ProductSearchStore {

    /** Number of active products matching the request, ignoring pagination. */
    long count(SearchRequest request);

    /**
     * One page of active products matching the request, ordered by name key ascending
     * and then id ascending. Pagination is applied by the database.
     */
    List<ProductView> findPage(SearchRequest request);
}
