# Product search

A small product search: a Spring Boot + MongoDB API and a React (Bootstrap) search page, built from the
search requirements of the Greenfield catalog spec. Per the brief, login, admin features and deployment are
out of scope.

## Run it

Prerequisites: Java 17+, Maven, Node 20+, Docker (for MongoDB only).

```bash
# 1. MongoDB
docker compose up -d

# 2. API on http://localhost:8080  (first start seeds 50,007 products and creates indexes)
cd backend && mvn spring-boot:run

# 3. UI on http://localhost:5173  (proxies /api to the API)
cd frontend && npm install && npm run dev
```

Set `MONGODB_URI` to use a different database. Set `app.seed.enabled=false` to skip seeding.

## Tests

```bash
cd backend  && mvn test      # unit, controller and end-to-end tests; no Docker needed
cd frontend && npm test      # component and API-client tests
```

The backend end-to-end tests run the full app against an in-memory MongoDB-protocol server over the whole
50,007-document seed, so they need no Docker. Run the app against the real MongoDB from compose as well
(see "Check the query plan" below).

## API

`GET /api/products/search?q=alpha&category=TOOLS&page=0&size=20`

| Param | Default | Rule |
|---|---|---|
| `q` | empty | trimmed, lowercased, max 80 chars; **literal prefix** of the product name; blank matches all |
| `category` | all | exactly `TOOLS`, `OFFICE` or `ELECTRONICS` (case-sensitive) |
| `page` | `0` | integer 0–1000 |
| `size` | `20` | integer 1–100 |

Only active products are searched, sorted by normalised name then id. Response:

```json
{ "items": [{ "id": "FIX-001", "name": "Alpha Drill", "category": "TOOLS", "priceCents": 10000 }],
  "page": 0, "size": 20, "total": 3, "totalPages": 1 }
```

Invalid input returns `400 {"error": "..."}`. A valid page past the end returns empty `items` with the real
`total`. Database failures return `503` without driver details.

## Design notes

- **No regex from user input.** Prefix search is a range query, `nameKey >= q AND nameKey < q'` where `q'` is
  `q` with its last code point incremented. `A+B` and `.*` are therefore plain text, and the index is used.
- **Indexes** `{active, nameKey, _id}` and `{active, category, nameKey, _id}` match the query shapes
  (equality, then range, then the remaining sort key), so MongoDB filters, sorts and pages from the index.
- **Pagination is in MongoDB** (`skip`/`limit`) with an exact `count`; the page query is skipped when the page
  is past the end.
- **UI:** 300 ms debounce; an aborted/stale response can never replace a newer one; the page resets to the
  first page when the query or category changes; loading, empty and error states, with retry.
- **The search endpoint is public**, because authentication was explicitly out of scope.
- Fixture prices other than FIX-001/002 were not in the spec and were chosen arbitrarily. The seeder wipes and
  reseeds `products` if it does not hold exactly 50,007 documents; it is a demo convenience.

### Check the query plan

```bash
docker compose exec mongo mongosh catalog --quiet --eval \
 'printjson(db.products.find({active:true,category:"TOOLS",nameKey:{$gte:"alpha",$lt:"alphb"}}).sort({nameKey:1,_id:1}).limit(20).explain("executionStats").queryPlanner.winningPlan)'
```

The winning plan should be an `IXSCAN` on `active_category_nameKey_id` with no `SORT` stage.

## AI assistance and verification

This was built with Claude (Anthropic) as an AI assistant, working from the spec: it drafted the API, React page
and tests, and the design choices above are the ones it made, listed so they can be questioned.

How the result was checked:

- Frontend: 15 tests pass and `npm run build` succeeds. The stale-response and page-reset tests were checked
  by deliberately breaking the code and confirming the tests fail.
- Backend logic (validation, prefix range, seed data, paging): exercised with a throwaway harness of 359
  assertions, including the spec's acceptance scenarios A3–A7 and a comparison of the range filter against
  `startsWith` over all 50,007 seed rows.
- The Spring wiring, MongoDB queries and integration tests were written without being executed by the AI
  (its sandbox could not download Maven dependencies), so they were checked by running locally:

  - [x] `mvn test` passes (60 tests, JDK 21)
  - [x] `npm test` passes (15 tests)
  - [x] app runs against a local MongoDB and seeds 50,007 products; for a category + prefix search the query
        plan is `LIMIT` → `FETCH` → `IXSCAN` on `active_category_nameKey_id`, with no `SORT` stage
  - [x] the UI loads the seeded catalogue in the browser (47,473 active products, ordered by name)
  - [ ] searched, paged, filtered and invalid-input cases tried by hand in the UI

Not covered: login/roles, the hide/unhide admin feature, Playwright browser tests, the benchmark script and
performance measurements, and deployment.
