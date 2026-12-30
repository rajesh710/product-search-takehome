package com.example.productsearch.mongo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.stereotype.Component;

/**
 * Creates the indexes the search queries are shaped around (equality fields first, then the
 * range field, then the remaining sort key), so MongoDB can filter, sort and paginate from
 * the index without an in-memory sort:
 *
 * <ul>
 *   <li>{@code {active, nameKey, _id}} serves "all categories" searches</li>
 *   <li>{@code {active, category, nameKey, _id}} serves category-filtered searches</li>
 * </ul>
 */
@Component
@Order(1)
class IndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(IndexInitializer.class);

    private final MongoTemplate mongo;

    IndexInitializer(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public void run(ApplicationArguments args) {
        IndexOperations indexes = mongo.indexOps(ProductDocument.COLLECTION);
        indexes.ensureIndex(new Index()
                .on("active", Sort.Direction.ASC)
                .on("nameKey", Sort.Direction.ASC)
                .on("_id", Sort.Direction.ASC)
                .named("active_nameKey_id"));
        indexes.ensureIndex(new Index()
                .on("active", Sort.Direction.ASC)
                .on("category", Sort.Direction.ASC)
                .on("nameKey", Sort.Direction.ASC)
                .on("_id", Sort.Direction.ASC)
                .named("active_category_nameKey_id"));
        log.info("Product search indexes are in place");
    }
}
