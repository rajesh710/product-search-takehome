package com.example.productsearch.mongo;

import com.example.productsearch.search.Category;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Persistence model of the {@code products} collection. Never returned from the API. */
@Document(collection = ProductDocument.COLLECTION)
public record ProductDocument(
        @Id String id,
        String name,
        String nameKey,
        Category category,
        int priceCents,
        boolean active) {

    public static final String COLLECTION = "products";
}
