# Corner Shelf implementation plan

This is the work list. A step is unfinished until the code and the tests in that step exist. Do not delete a starter, a test, or a store to get past a failure.

## Starters that stay enabled

- Spring Modulith (`spring-modulith-starter-core` and `spring-modulith-starter-test`)
- Jakarta Persistence with Hibernate (`spring-boot-starter-data-jpa`), `ddl-auto` `validate`
- Liquibase for every schema change
- Redis and Spring Session
- Elasticsearch (`spring-boot-starter-data-elasticsearch`)
- Spring Security, the OAuth2 client, and `okta-spring-boot-starter` 3.1.0
- Postgres driver

`compose.yaml` runs Postgres, Redis, and Elasticsearch. Okta issuer, client id, and client secret come from configuration. The shopper test points that issuer at a local authorization server. The starter stays enabled.

## Modules

One process. Modules: `catalog`, `inventory`, `pricing`, `cart`, `customer`, `order`, `payment`, `shipping`, `notification`, `orderflow`, `shop`. Shared `common`, `money`, and `web` are open. `payment` and `shipping` do not depend on `order`. `order` calls their public APIs. `notification` depends on `order` for the receipt mark. `orderflow` is the Temporal worker. A Kafka consumer starts one workflow per order id. That workflow ships that order. It does not own the order rows.

Public types live in the module root. Entities, Spring Data repositories, Redis stores, and HTTP records live in subpackages. Checkout and the shop snapshot call public APIs. `ApplicationModules.verify()` is the boundary test. Spring Modulith runs it with ArchUnit: no cycles, no use of another module's internal types, and only the dependencies named on each module. There is no second ArchUnit suite. Pricing may depend on catalog. Catalog does not depend on pricing. Deal endpoints live in `pricing`.

## Postgres through Hibernate

Replace `JdbcClient` stores in the same change that introduces the entities. Delete `ProductStore`, `OrderStore`, `FulfillmentStore`, and `OutboxStore`.

Entities: product (book, gadget, gift card), stock, customer, order, order line, fulfillment job, receipt outbox. Map them to the sealed shop types at the module boundary. Money stays a `BigDecimal` value. No `double`.

Stock reservation locks rows with `PESSIMISTIC_WRITE` in sku order, checks every line, then decrements, inside the order transaction. A short line rolls the transaction back. No `Hashtable`. No in-memory `Inventory` constructor.

There is no cart table.

## Redis

Cart lines and undo commands stay in Redis under `corner-shelf:cart:{id}` for 72 hours. Checkout deletes the key after the Postgres transaction commits. Recently viewed is session attribute `corner-shelf.recent` (LinkedHashSet, at most five, oldest first). The session is stored in Redis.

The only cart lock is a Guava `Striped<Lock>` owned by `CartService`, held across the Redis read, the change, and the Redis write. The same cart id always hashes to the same stripe. `synchronized` on a `Cart` instance is removed. `synchronized (cart)` in `OrderProcessor` is removed. Pricing reads the catalog before that lock is taken.

## Language constructs that stay, and where

- Sealed `Product`. Gift cards are shippable and not discountable. `PricedCatalog` and `biggestSavings` use `T extends Product & Discountable & Shippable`.
- `DiscountRule` anonymous class for the three-method gadget flash sale. Lambda for the one-method undo.
- `Cart.Line` inner class. `Order.Line` static snapshot. Receipt layout local class.
- `Deque` on the cart for undo.
- `DockOrder` builds a `PriorityQueue` from the unshipped jobs locked for that ship call and polls once. The board does not keep a queue field.
- `MailOrder` builds a `Queue` from the unsent outbox rows locked for that send call and polls once. The outbox does not keep a deque field.
- `Comparable` for sku, money, and category. Comparators for name and price on the list just loaded.
- `Catalog` / `BookShelf` for a shelf loaded for one request. `PricedCatalog` for one deal calculation. Neither is saved.
- `TreeSet` for the category menu and the tag menu of one request. `TreeMap` for the stock snapshot of one request, filled from the rows just loaded.
- Wildcards in `CatalogQueries`: `? extends`, `? super`, unbounded `?`.
- `sortedNaturally` is the method bounded only by `Comparable<? super T>`.
- Pattern switches for sealed shop types and for the entity hierarchy.
- Records for HTTP bodies in the owning feature. Enums for speed and status. `Optional` for an empty dock or outbox.

## Language constructs that are removed

- `Hashtable` and `synchronized` in `Inventory`
- `InMemoryRepository`, the in-memory `BookRepository`, and `ProductIndex` (`HashMap`, `TreeMap`, `HashSet`, `TreeSet`, and `synchronized` on every read) as a second catalog
- `Repository` / `AuditableRepository` ports that only existed for that in-memory store
- The email `HashSet` in `CustomerDirectory`
- Queue fields on `FulfillmentBoard` and `ReceiptOutbox`
- `synchronized` on `Cart` and on the cart object inside `OrderProcessor`
- Null-repository constructors that switch a production service to memory

## Search and login

`GET /api/search?q=` queries Elasticsearch. The index is rebuilt from the catalog after seed and on later boots.

Login is OAuth2 / OIDC through the Okta starter's client registration. A successful login stores the shopper's email as a customer. Cart, checkout, shipping, and the outbox require that login. Catalog reads, search, and the shop snapshot stay public. Checkout rejects an email that is not the signed-in shopper. CSRF stays on for session cookie requests.

## Tests

`gradlew test` is the unit suite. It does not start Docker.

- Unit tests cover discount rules, generic shelves, undo, `DockOrder`, and `MailOrder`. They do not construct a second inventory, dock, or outbox.
- `ApplicationModules.verify()`, including each module's `allowedDependencies`.
- SpotBugs 4.10.4 runs from `gradlew check` (and `spotbugsMain`). It reports bytecode bug patterns on Java 25. It is not the boundary check.

`gradlew integrationTest` is the shopper suite. Run it when persistence, HTTP, login, search, or checkout changed. Testcontainers for Postgres, Redis, Elasticsearch 9.2.8 (Boot 4.0.8 ships the Elasticsearch Java client 9.2.9; an 8.x server rejects that client), Kafka, and Temporal, plus a local OIDC server for login: browse, search, login, recent views, cart, conflict when stock is short, undo, a declined card that leaves stock and the cart, standard checkout authorized once, express checkout, stock rows, one customer, both orders shipped and captured with a tracking number, confirmation email and SMS for each order, two overlapping adds on one cart id.

## Design doc

Update `docs/ecommerce-design.md` only after this code is what the tests run. Remove the JDBC store description, the in-memory catalog, and the claim that login and search are absent.

## Attempt budget and order facts

`ShopperAttempts` is a `ConcurrentHashMap` of recent attempt times. `compute` replaces one shopper's window. Cart writes allow 40 per minute. Checkout allows 8 per minute. The forty-first cart write and the ninth checkout return 429. The map is not a copy of Postgres or Redis.

Checkout calls the payment service over HTTP before it opens the order transaction. A decline returns HTTP 402 and does not reserve stock. An approval is followed by one transaction that commits the claim, the stock reserve, the order, the fulfillment job, the receipt row, the customer, `PaymentAuthorized`, and `OrderPlaced`. If that transaction does not commit, checkout cancels the authorization. The relay then sends Kafka topic `order.OrderPlaced` with the order id as the key. The `corner-fulfillment` consumer starts one Temporal workflow whose id is that order id. A second delivery does not start another. The workflow ships, captures the authorization, and publishes `OrderShipped`. The HTTP call returns when the order transaction commits.
