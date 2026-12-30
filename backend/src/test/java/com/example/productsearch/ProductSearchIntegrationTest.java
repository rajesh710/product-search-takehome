package com.example.productsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.productsearch.mongo.ProductDocument;
import com.example.productsearch.mongo.SeedData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * End-to-end through the real controller, validation and MongoDB queries, against the full
 * 50,007-document seed. Uses an in-memory MongoDB wire-protocol server, so no Docker is needed.
 * (The same queries run against a real MongoDB via {@code docker compose up}.)
 */
@SpringBootTest(properties = "app.seed.enabled=false")
@AutoConfigureMockMvc
class ProductSearchIntegrationTest {

    private static final MongoServer SERVER = new MongoServer(new MemoryBackend());
    private static final InetSocketAddress ADDRESS = SERVER.bind();
    private static boolean seeded;

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri",
                () -> "mongodb://localhost:" + ADDRESS.getPort() + "/catalog_it");
    }

    @AfterAll
    static void stopServer() {
        SERVER.shutdownNow();
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    MongoTemplate mongo;

    @BeforeEach
    void seedOnce() {
        if (seeded) {
            return; // searching never mutates data, so one seed serves every test
        }
        mongo.remove(new Query(), ProductDocument.COLLECTION);
        List<ProductDocument> all = SeedData.all();
        for (int from = 0; from < all.size(); from += 1_000) {
            mongo.insert(all.subList(from, Math.min(from + 1_000, all.size())), ProductDocument.COLLECTION);
        }
        seeded = true;
    }

    // ---- helpers

    private JsonNode search(String... nameValuePairs) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/products/search");
        for (int i = 0; i < nameValuePairs.length; i += 2) {
            request.param(nameValuePairs[i], nameValuePairs[i + 1]);
        }
        String body = mvc.perform(request).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private static List<String> ids(JsonNode response) {
        List<String> ids = new ArrayList<>();
        response.get("items").forEach(item -> ids.add(item.get("id").asText()));
        return ids;
    }

    private static List<ProductDocument> expected(String prefix) {
        return SeedData.all().stream()
                .filter(ProductDocument::active)
                .filter(product -> product.nameKey().startsWith(prefix))
                .sorted(Comparator.comparing(ProductDocument::nameKey).thenComparing(ProductDocument::id))
                .toList();
    }

    // ---- acceptance scenarios

    @Test
    void trimmedCaseInsensitivePrefixWithCategoryReturnsActiveMatchesInOrder() throws Exception {
        JsonNode response = search("q", " ALPHA ", "category", "TOOLS");

        assertThat(ids(response)).containsExactly("FIX-001", "FIX-002", "FIX-003"); // FIX-004 is hidden
        assertThat(response.get("total").asLong()).isEqualTo(3);
        assertThat(response.get("totalPages").asLong()).isEqualTo(1);
    }

    @Test
    void plusSignMatchesLiterallyAndRegexCharactersAreNotPatterns() throws Exception {
        assertThat(ids(search("q", "A+B"))).containsExactly("FIX-005");

        JsonNode wildcard = search("q", ".*");
        assertThat(wildcard.get("total").asLong()).isZero();
        assertThat(wildcard.get("items")).isEmpty();
    }

    @Test
    void categoryFilterNarrowsResultsAndUnknownCategoryIsRejected() throws Exception {
        assertThat(ids(search("q", "alpha", "category", "OFFICE"))).containsExactly("FIX-007");

        mvc.perform(get("/api/products/search").param("category", "TO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void paginationReportsTotalsAndOutOfRangePageIsEmptyWithUnchangedTotal() throws Exception {
        JsonNode first = search("q", "alpha", "category", "TOOLS", "size", "2", "page", "0");
        assertThat(ids(first)).containsExactly("FIX-001", "FIX-002");
        assertThat(first.get("total").asLong()).isEqualTo(3);
        assertThat(first.get("totalPages").asLong()).isEqualTo(2);

        assertThat(ids(search("q", "alpha", "category", "TOOLS", "size", "2", "page", "1")))
                .containsExactly("FIX-003");

        JsonNode beyond = search("q", "alpha", "category", "TOOLS", "size", "2", "page", "2");
        assertThat(beyond.get("items")).isEmpty();
        assertThat(beyond.get("total").asLong()).isEqualTo(3);
        assertThat(beyond.get("totalPages").asLong()).isEqualTo(2);
    }

    @Test
    void invalidInputIsRejectedWith400AndNoMatchesGivesZeroTotals() throws Exception {
        for (String[] bad : new String[][] {
                {"page", "-1"}, {"page", "1001"}, {"size", "0"}, {"size", "101"},
                {"size", "abc"}, {"q", "x".repeat(81)}}) {
            mvc.perform(get("/api/products/search").param(bad[0], bad[1]))
                    .andExpect(status().isBadRequest());
        }

        JsonNode none = search("q", "zzzz-nothing-starts-with-this");
        assertThat(none.get("total").asLong()).isZero();
        assertThat(none.get("totalPages").asLong()).isZero();
    }

    // ---- behaviour over the full seed

    @Test
    void responseItemsExposePublicFieldsOnly() throws Exception {
        JsonNode item = search("q", "alpha drill", "size", "1").get("items").get(0);

        Set<String> fields = new TreeSet<>();
        item.fieldNames().forEachRemaining(fields::add);
        assertThat(fields).containsExactly("category", "id", "name", "priceCents");
    }

    @Test
    void broadSearchIsOrderedByNameKeyThenIdAndPagedByTheDatabase() throws Exception {
        List<ProductDocument> all = expected("");

        JsonNode page0 = search("size", "100", "page", "0");
        JsonNode page1 = search("size", "100", "page", "1");

        assertThat(page0.get("total").asLong()).isEqualTo(all.size());
        assertThat(page0.get("totalPages").asLong()).isEqualTo((all.size() + 99) / 100);
        assertThat(ids(page0)).isEqualTo(all.subList(0, 100).stream().map(ProductDocument::id).toList());
        assertThat(ids(page1)).isEqualTo(all.subList(100, 200).stream().map(ProductDocument::id).toList());
    }

    @Test
    void walkingEveryPageReturnsEachMatchExactlyOnceInOrder() throws Exception {
        String prefix = "rapid hammer";
        List<String> expectedIds = expected(prefix).stream().map(ProductDocument::id).toList();
        assertThat(expectedIds).isNotEmpty();

        List<String> seen = new ArrayList<>();
        long totalPages = 1;
        for (int page = 0; page < totalPages; page++) {
            JsonNode response = search("q", prefix, "size", "10", "page", String.valueOf(page));
            totalPages = response.get("totalPages").asLong();
            seen.addAll(ids(response));
        }

        assertThat(seen).isEqualTo(expectedIds);
    }
}
