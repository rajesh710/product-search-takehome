package com.example.productsearch.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SearchRequestTest {

    @Test
    void appliesDefaultsWhenParametersAreMissing() {
        SearchRequest request = SearchRequest.of(null, null, null, null);

        assertThat(request.prefix()).isEmpty();
        assertThat(request.category()).isNull();
        assertThat(request.page()).isZero();
        assertThat(request.size()).isEqualTo(20);
    }

    @Test
    void trimsAndLowercasesQuery() {
        assertThat(SearchRequest.of("  ALPHA ", null, null, null).prefix()).isEqualTo("alpha");
    }

    @Test
    void keepsRegexCharactersLiteral() {
        assertThat(SearchRequest.of("A+B", null, null, null).prefix()).isEqualTo("a+b");
        assertThat(SearchRequest.of(".*", null, null, null).prefix()).isEqualTo(".*");
    }

    @Test
    void blankQueryAndBlankCategoryMeanNoFilter() {
        SearchRequest request = SearchRequest.of("   ", "  ", null, null);

        assertThat(request.prefix()).isEmpty();
        assertThat(request.category()).isNull();
    }

    @Test
    void parsesCategoryAfterTrimming() {
        assertThat(SearchRequest.of(null, " OFFICE ", null, null).category()).isEqualTo(Category.OFFICE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"TO", "tools", "Tools", "FOOD", "TOOLS,OFFICE"})
    void rejectsUnknownOrDifferentlyCasedCategory(String category) {
        assertThatThrownBy(() -> SearchRequest.of(null, category, null, null))
                .isInstanceOf(InvalidSearchRequestException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "1001", "abc", "1.5", "", "99999999999"})
    void rejectsInvalidPage(String page) {
        assertThatThrownBy(() -> SearchRequest.of(null, null, page, null))
                .isInstanceOf(InvalidSearchRequestException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "101", "-5", "abc", "20.0", ""})
    void rejectsInvalidSize(String size) {
        assertThatThrownBy(() -> SearchRequest.of(null, null, null, size))
                .isInstanceOf(InvalidSearchRequestException.class);
    }

    @Test
    void acceptsBoundaryValues() {
        assertThat(SearchRequest.of(null, null, "0", "1").size()).isEqualTo(1);
        assertThat(SearchRequest.of(null, null, "1000", "100").page()).isEqualTo(1000);
    }

    @Test
    void queryLengthIsLimitedToEightyCharactersAfterTrim() {
        String eighty = "x".repeat(80);

        assertThat(SearchRequest.of("  " + eighty + "  ", null, null, null).prefix()).isEqualTo(eighty);
        assertThatThrownBy(() -> SearchRequest.of(eighty + "x", null, null, null))
                .isInstanceOf(InvalidSearchRequestException.class);
    }

    @Test
    void computesOffsetFromPageAndSize() {
        assertThat(SearchRequest.of(null, null, "3", "25").offset()).isEqualTo(75L);
        assertThat(SearchRequest.of(null, null, "1000", "100").offset()).isEqualTo(100_000L);
    }
}
