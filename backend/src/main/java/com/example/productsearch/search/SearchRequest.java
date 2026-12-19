package com.example.productsearch.search;

import java.util.Locale;

/**
 * A validated, normalised search request.
 *
 * <p>All raw HTTP parameters are accepted as strings and parsed here so that every
 * kind of bad input (non-numeric size, unknown category, over-long query, ...) ends up
 * as an {@link InvalidSearchRequestException} (HTTP 400) rather than a framework
 * conversion error or a 500.
 */
public record SearchRequest(String prefix, Category category, int page, int size) {

    public static final int MAX_QUERY_LENGTH = 80;
    public static final int DEFAULT_PAGE = 0;
    public static final int MAX_PAGE = 1000;
    public static final int DEFAULT_SIZE = 20;
    public static final int MIN_SIZE = 1;
    public static final int MAX_SIZE = 100;

    /**
     * @param category {@code null} means "all categories"
     */
    public SearchRequest {
        if (prefix == null) {
            throw new IllegalArgumentException("prefix must not be null (use an empty string)");
        }
    }

    public static SearchRequest of(String q, String category, String page, String size) {
        return new SearchRequest(
                normalizeQuery(q),
                parseCategory(category),
                parseInt("page", page, DEFAULT_PAGE, 0, MAX_PAGE),
                parseInt("size", size, DEFAULT_SIZE, MIN_SIZE, MAX_SIZE));
    }

    /** Offset of the first item of the requested page. */
    public long offset() {
        return (long) page * size;
    }

    static String normalizeQuery(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.strip();
        if (trimmed.length() > MAX_QUERY_LENGTH) {
            throw new InvalidSearchRequestException(
                    "q must be at most " + MAX_QUERY_LENGTH + " characters");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    static Category parseCategory(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.strip();
        if (trimmed.isEmpty()) {
            return null;
        }
        // Exact, case-sensitive match on purpose: valueOf is not used because it
        // throws IllegalArgumentException with a message we do not want to echo back.
        for (Category candidate : Category.values()) {
            if (candidate.name().equals(trimmed)) {
                return candidate;
            }
        }
        throw new InvalidSearchRequestException("category must be one of TOOLS, OFFICE, ELECTRONICS");
    }

    static int parseInt(String name, String raw, int defaultValue, int min, int max) {
        if (raw == null) {
            return defaultValue;
        }
        int value;
        try {
            value = Integer.parseInt(raw.strip());
        } catch (NumberFormatException e) {
            throw new InvalidSearchRequestException(name + " must be an integer");
        }
        if (value < min || value > max) {
            throw new InvalidSearchRequestException(
                    name + " must be between " + min + " and " + max);
        }
        return value;
    }
}
