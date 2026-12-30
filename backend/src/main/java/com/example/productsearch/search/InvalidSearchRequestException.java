package com.example.productsearch.search;

/** Thrown when a search request parameter fails validation. Maps to HTTP 400. */
public class InvalidSearchRequestException extends RuntimeException {

    public InvalidSearchRequestException(String message) {
        super(message);
    }
}
