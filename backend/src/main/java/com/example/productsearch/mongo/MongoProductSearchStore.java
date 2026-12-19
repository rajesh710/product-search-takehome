package com.example.productsearch.mongo;

import com.example.productsearch.search.ProductSearchStore;
import com.example.productsearch.search.ProductView;
import com.example.productsearch.search.SearchRequest;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

/**
 * Explicit, index-friendly MongoDB queries. Filtering, sorting and pagination all happen
 * in the database; nothing is loaded into the JVM beyond the requested page.
 */
@Repository
class MongoProductSearchStore implements ProductSearchStore {

    static final String ACTIVE = "active";
    static final String NAME_KEY = "nameKey";
    static final String CATEGORY = "category";
    static final String ID = "_id";

    private final MongoTemplate mongo;

    MongoProductSearchStore(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public long count(SearchRequest request) {
        return mongo.count(filter(request), ProductDocument.class);
    }

    @Override
    public List<ProductView> findPage(SearchRequest request) {
        Query query = filter(request)
                .with(Sort.by(Sort.Order.asc(NAME_KEY), Sort.Order.asc(ID))) // deterministic tie-break
                .skip(request.offset())
                .limit(request.size());
        query.fields().include("name").include(CATEGORY).include("priceCents"); // public fields only (+ _id)
        return mongo.find(query, ProductView.class, ProductDocument.COLLECTION);
    }

    /** Always restricts to active products; q and category are ANDed when present. */
    static Query filter(SearchRequest request) {
        Query query = new Query(Criteria.where(ACTIVE).is(true));

        if (!request.prefix().isEmpty()) {
            Criteria nameRange = Criteria.where(NAME_KEY).gte(request.prefix());
            Optional<String> upper = PrefixRange.upperBoundExclusive(request.prefix());
            upper.ifPresent(nameRange::lt);
            query.addCriteria(nameRange);
        }
        if (request.category() != null) {
            query.addCriteria(Criteria.where(CATEGORY).is(request.category().name()));
        }
        return query;
    }
}
