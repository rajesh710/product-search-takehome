package com.example.productsearch.mongo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SeedDataTest {

    @Test
    void producesFiftyThousandGeneratedRowsPlusSevenFixtures() {
        assertThat(SeedData.fixtures()).hasSize(7);
        assertThat(SeedData.generated()).hasSize(50_000);
        assertThat(SeedData.all()).hasSize(50_007);
    }

    @Test
    void idsAreUniqueAndNameKeysAreLowercasedNames() {
        List<ProductDocument> all = SeedData.all();

        assertThat(all.stream().map(ProductDocument::id).collect(Collectors.toSet())).hasSize(all.size());
        assertThat(all).allSatisfy(product ->
                assertThat(product.nameKey()).isEqualTo(product.name().toLowerCase(Locale.ROOT)));
    }

    @Test
    void generatedRowsNeverCollideWithFixturePrefixes() {
        assertThat(SeedData.generated())
                .noneMatch(product -> product.nameKey().startsWith("alpha"))
                .noneMatch(product -> product.nameKey().startsWith("a+b"));
    }

    @Test
    void generationIsDeterministic() {
        assertThat(SeedData.generated()).isEqualTo(SeedData.generated());
    }

    @Test
    void exactlyOneFixtureIsHidden() {
        assertThat(SeedData.fixtures()).filteredOn(product -> !product.active())
                .extracting(ProductDocument::id).containsExactly("FIX-004");
    }
}
