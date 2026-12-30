package com.example.productsearch.mongo;

import java.util.Optional;

/**
 * Turns a literal prefix into a half-open string range {@code [prefix, upperBound)}.
 *
 * <p>This is how prefix matching is done without a regular expression: user input is
 * never interpreted as a pattern, so characters such as {@code . * + ( [} are plain
 * characters, and the range scan can use the {@code nameKey} index efficiently.
 *
 * <p>MongoDB compares strings by their UTF-8 bytes, which orders strings the same way as
 * comparing their Unicode code points, so incrementing the last code point yields the
 * smallest string that is greater than every string starting with the prefix.
 */
final class PrefixRange {

    private PrefixRange() {
    }

    /**
     * @return the exclusive upper bound, or empty if no finite bound exists (the prefix is
     *         empty or consists only of the highest Unicode code point)
     */
    static Optional<String> upperBoundExclusive(String prefix) {
        int end = prefix.length();
        while (end > 0) {
            int codePoint = prefix.codePointBefore(end);
            int start = end - Character.charCount(codePoint);
            if (codePoint < Character.MAX_CODE_POINT) {
                int next = codePoint + 1;
                if (next >= Character.MIN_SURROGATE && next <= Character.MAX_SURROGATE) {
                    next = Character.MAX_SURROGATE + 1; // surrogates are not valid scalar values
                }
                return Optional.of(prefix.substring(0, start) + new String(Character.toChars(next)));
            }
            end = start; // highest code point cannot be incremented: carry to the previous one
        }
        return Optional.empty();
    }
}
