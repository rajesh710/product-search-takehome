package com.example.productsearch.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.productsearch.api.ProductSearchResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProductSearchServiceTest {

    /** Hand-written fake: serves a fixed total and records whether a page was fetched. */
    private static final class FakeStore implements ProductSearchStore {
        private final long total;
        private final List<ProductView> page;
        int findPageCalls;

        FakeStore(long total, List<ProductView> page) {
            this.total = total;
            this.page = page;
        }

        @Override
        public long count(SearchRequest request) {
            return total;
        }

        @Override
        public List<ProductView> findPage(SearchRequest request) {
            findPageCalls++;
            return page;
        }
    }

    private static ProductView view(String id) {
        return new ProductView(id, "Name " + id, Category.TOOLS, 1000);
    }

    @Test
    void mapsItemsAndComputesTotalPagesWithCeiling() {
        FakeStore store = new FakeStore(3, List.of(view("A"), view("B")));
        ProductSearchService service = new ProductSearchService(store);

        ProductSearchResponse response = service.search(SearchRequest.of("alpha", "TOOLS", "0", "2"));

        assertThat(response.items()).extracting("id").containsExactly("A", "B");
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.total()).isEqualTo(3);
        assertThat(response.totalPages()).isEqualTo(2);
    }

    @Test
    void exactMultipleOfPageSizeDoesNotAddAnExtraPage() {
        ProductSearchService service = new ProductSearchService(new FakeStore(40, List.of(view("A"))));

        assertThat(service.search(SearchRequest.of(null, null, "0", "20")).totalPages()).isEqualTo(2);
    }

    @Test
    void noMatchesGivesZeroTotalAndZeroPages() {
        FakeStore store = new FakeStore(0, List.of());
        ProductSearchService service = new ProductSearchService(store);

        ProductSearchResponse response = service.search(SearchRequest.of("nothing", null, null, null));

        assertThat(response.items()).isEmpty();
        assertThat(response.total()).isZero();
        assertThat(response.totalPages()).isZero();
        assertThat(store.findPageCalls).isZero();
    }

    @Test
    void validPageBeyondTheEndReturnsNoItemsButKeepsTheTotal() {
        FakeStore store = new FakeStore(3, List.of(view("A")));
        ProductSearchService service = new ProductSearchService(store);

        ProductSearchResponse response = service.search(SearchRequest.of(null, null, "2", "2"));

        assertThat(response.items()).isEmpty();
        assertThat(response.total()).isEqualTo(3);
        assertThat(response.totalPages()).isEqualTo(2);
        assertThat(store.findPageCalls).isZero(); // no pointless deep skip in the database
    }
}
