package com.example.productsearch.mongo;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/**
 * Loads the deterministic 50,007-document seed. Demo convenience: if the collection does not
 * hold exactly the expected number of documents it is emptied and reseeded. Disable with
 * {@code app.seed.enabled=false}.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final int BATCH_SIZE = 1_000;

    private final MongoTemplate mongo;

    DataSeeder(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public void run(ApplicationArguments args) {
        long existing = mongo.count(new Query(), ProductDocument.COLLECTION);
        if (existing == SeedData.TOTAL) {
            log.info("Seed already present ({} products), skipping", existing);
            return;
        }

        log.info("Seeding products (found {}, expected {})", existing, SeedData.TOTAL);
        mongo.remove(new Query(), ProductDocument.COLLECTION);

        List<ProductDocument> all = SeedData.all();
        for (int from = 0; from < all.size(); from += BATCH_SIZE) {
            List<ProductDocument> batch = all.subList(from, Math.min(from + BATCH_SIZE, all.size()));
            mongo.insert(batch, ProductDocument.COLLECTION);
        }
        log.info("Seeded {} products", all.size());
    }
}
