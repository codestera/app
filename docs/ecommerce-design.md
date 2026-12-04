# Corner Shelf

A small online shop that sells books, desk gadgets, and gift cards. This document is the design. The code under `src/main/java/com/fgc/app` is the implementation of this design, using plain Java and Spring Boot.

Corner Shelf is one process with JSON over HTTP. Postgres is the record for products, stock, customers, orders, fulfillment jobs, and the confirmation-email outbox. The cart, its undo stack, and recently viewed items stay with the shopper: Redis holds the cart and undo commands, and the HTTP session (also stored in Redis) holds recently viewed skus.

## How to run

Start Postgres, Redis, Elasticsearch, and Kafka, then the app:

```text
docker compose up -d
gradlew.bat bootRun
```

`compose.yaml` publishes Postgres on port 5432 (`corner` / `corner` / `corner_shelf`), Redis on port 6379, Elasticsearch 9.2.8 on port 9200, and Kafka on port 9092. The Java client is 9.2.9, from the Boot starter. An 8.x server does not answer that client. Override the connection with `CORNER_DB_URL`, `CORNER_DB_USER`, `CORNER_DB_PASSWORD`, `CORNER_REDIS_HOST`, `CORNER_REDIS_PORT`, `CORNER_ELASTIC_URL`, and `CORNER_KAFKA_BOOTSTRAP`. Login uses the Okta starter: `OKTA_OAUTH2_ISSUER`, `OKTA_OAUTH2_CLIENT_ID`, and `OKTA_OAUTH2_CLIENT_SECRET`.

The API listens on `http://localhost:8080`. Catalog reads, search, and `GET /api/shop` are public. Creating a cart, changing it, checkout, shipping, and the outbox require an OAuth login.

Tests:

```text
gradlew.bat test
gradlew.bat check
gradlew.bat integrationTest
```

`test` is the unit suite: discount rules, shelves, undo, the dock ordering, the mail ordering, the per-shopper attempt window, and `ApplicationModules.verify()`. It does not start Docker. `check` adds SpotBugs. `integrationTest` is the shopper path and starts Postgres, Redis, Elasticsearch, and Kafka with Testcontainers, plus a local OpenID server. Run that when persistence, HTTP, login, search, checkout, or the order event changed.

## The shopping story

1. A customer browses the catalog. Books and gadgets can be discounted. Gift cards cannot.
2. They add items to a cart. Each add can be undone, last action first.
3. Checkout prices the cart, adds a shipping fee, reserves stock, prints a receipt, and places the order.
4. Confirmation emails leave in the order the checkouts happened (a fair line).
5. The warehouse ships express orders before standard ones, and earlier orders first when the speed is the same.

That split is why the shop has both a first-in-first-out queue and a priority queue.

## Where data lives

| Data | Store | Why |
| --- | --- | --- |
| Cart lines and the undo stack | Redis, key `corner-shelf:cart:{id}`, 72 hour TTL | A cart belongs to the shopper who is here now. Undo only matters while they are on the site. Checkout deletes the key after Postgres commits. |
| Recently viewed skus | HTTP session attribute `corner-shelf.recent` | Per browser, not a global list. Spring Session stores that session in Redis. |
| Products, tags, stock | Postgres | The catalog and on-hand counts are the shop's record. |
| Customers, orders, order lines | Postgres | A placed order has to survive a restart. |
| Fulfillment jobs, confirmation-email outbox | Postgres | The dock and the mail room rebuild their queues from unshipped and unsent rows. |
| `event_publication` | Postgres | The transactional outbox. The checkout transaction inserts the row with the order. After that commit, the relay sends it to Kafka and marks the row complete. A restart sends any row that is still incomplete. |
| Per-shopper attempt times | `ConcurrentHashMap` in this process | A one-minute budget for cart writes and for checkout. It is not a copy of a database row. |

There is no cart table. A shopper signs in with OAuth before creating a cart or checking out. `customer_account` remembers that email. The same email is one customer.

### Catalog

| SKU | Kind | Name | List price | Notes |
| --- | --- | --- | --- | --- |
| `book-generics` | book | Java Generics in Practice | 42.00 USD | 10% off, because it is at least 30.00 |
| `book-spring` | book | Spring Boot Field Notes | 35.00 USD | 10% off |
| `book-structures` | book | Data Structures Pocket Guide | 18.00 USD | no percent-off; under 30.00 |
| `gadget-lamp` | gadget | USB-C Desk Lamp | 24.00 USD | no flash sale; under 50.00 |
| `gadget-keypad` | gadget | Mechanical Keypad | 79.00 USD | 5.00 off flash sale |
| `card-25` | gift card | Corner Shelf Gift Card | 25.00 USD | never discounted |

Each SKU starts with 5 units on hand.

Shipping: standard is 4.00 USD, express is 12.00 USD. Express is still packed first.

Sale prices used by checkout:

- Java Generics in Practice: 37.80
- Spring Boot Field Notes: 31.50
- Data Structures Pocket Guide: 18.00
- USB-C Desk Lamp: 24.00
- Mechanical Keypad: 74.00
- Corner Shelf Gift Card: 25.00

The biggest book savings is the generics book (4.20). The biggest gadget savings is the keypad (5.00). The cheapest book is not the biggest deal.

## Request flow

```text
GET  /api/products            browse
POST /api/carts               create a cart
POST /api/carts/{id}/items    add
POST /api/carts/{id}/undo     pop the undo stack
POST /api/checkout            authorize the card, then reserve stock and publish the order
POST /api/outbox/next         mark the oldest confirmation still waiting
POST /api/fulfillment/next    ship the highest-priority order still waiting
```

`CheckoutService` picks `StandardOrderProcessor` or `ExpressOrderProcessor`. Both subclasses share `OrderProcessor`. Pricing happens before the cart is locked again, so an add and a checkout cannot deadlock. The card is a `tok_` token. A raw card number is rejected before any payment call. Checkout then calls the payment service over HTTP with an `Idempotency-Key`, outside any database transaction. The client reuses one HTTP connection pool. Its connect timeout is 30 seconds and its response timeout is 80 seconds, the defaults published by Stripe's Java client (`DEFAULT_CONNECT_TIMEOUT` and `DEFAULT_READ_TIMEOUT`). A connection failure, HTTP 500, or HTTP 503 is retried twice, with at least 500 milliseconds between tries, which is that client's `maxNetworkRetries` and `minNetworkRetriesDelay`. Capture and cancel send their own `Idempotency-Key`. A decline is HTTP 402 from that service. Stock is not reserved, and the cart stays. An approval returns `requires_capture`. One database transaction then claims the checkout, reserves stock, saves the order as authorized, writes the fulfillment job, the receipt row, and the customer, and publishes `PaymentAuthorized` and `OrderPlaced`. If that transaction does not commit, checkout cancels the authorization. The claim is inserted and flushed before stock is locked. A second checkout with the same shopper and key returns that order and does not authorize or reserve again. The same key with a different cart or speed is rejected. With no `Idempotency-Key` header, the cart id is the key. Redis is cleared after that commit. Kafka delivery of `OrderPlaced` is at-least-once. The `corner-fulfillment` consumer starts one Temporal workflow whose id is the order id, and a second delivery does not start another. The workflow ships. Shipping captures the authorization at the payment service, buys one label keyed by the order id (`CS` plus the first 16 hex characters of that id), and publishes `OrderShipped`. The `corner-notification` consumer sends `ORDER_CONFIRMED` from `PaymentAuthorized` and `SHIPPED` from `OrderShipped`. `Notices` writes one email, and one SMS when a phone was given. The notice primary key is the order, the channel, and the kind, so a redelivery does not send again. Capture does not run from a Kafka consumer. Checkout returns when the order transaction commits. The dock and the mail room stay available as an HTTP drain of any Postgres row the consumers have not finished.

Cart creates, adds, and undos, and checkout, each count toward that shopper's minute. The forty-first cart write or the ninth checkout in that minute returns HTTP 429. The budget is a `ConcurrentHashMap` of attempt times for this process.

## Where each Java feature lives

| Feature | Shop use | Type |
| --- | --- | --- |
| Interface | Identity, shipping, discounts, quantity | `Identifiable`, `Shippable`, `Discountable`, `SkuQuantity`, `DiscountRule` |
| Interface default method | "Is this light enough for an envelope?" | `Shippable.lightEnoughForEnvelope` |
| Abstract class | Checkout steps that every speed shares | `OrderProcessor` |
| Concrete inheritance | Book, gadget, and gift card are products; standard and express checkout are processors | `Book`, `Gadget`, `GiftCard`, `StandardOrderProcessor`, `ExpressOrderProcessor` |
| Sealed hierarchy | The shop sells only those three kinds, so switches can be exhaustive | `Product` |
| Generic interface | Id type is a type parameter | `Identifiable<ID>` |
| Generic class, one bound | A shelf of one product type, loaded for one request | `Catalog<T extends Product>` |
| Generic class, class + interfaces | Only products that are both discountable and shippable. Gift cards are shippable and still cannot enter | `PricedCatalog<T extends Product & Discountable & Shippable>` |
| Generic record, class + interfaces | The winning deal is a discountable, shippable product plus its prices | `Deal<T extends Product & Discountable & Shippable>` |
| Subclass of a generic class | Books have an author query the other shelves do not | `BookShelf` |
| Method, one bound | Gift cards sorted by name; "priced at or under"; anything with a natural order, such as categories | `CatalogQueries.sortedByName`, `pricedUnder`, `sortedNaturally` |
| Method, class + interfaces | Sku order, and biggest savings next to the price engine so the catalog does not depend on pricing | `sortedBySku`, `DealQueries.biggestSavings` |
| Wildcard `? extends` (producer) | Read any product list as products; read any shelf as a `Catalog<? extends Product>` | `listValue`, `names` |
| Wildcard `? super` (consumer) | Pour a book list into a `List<Product>`; collect ids into a `Set<String>` | `copyInto`, `collectIds` |
| Unbounded `?` | One counter for products, categories, or tags | `count` |
| Invariance | `Catalog<Book>` is not a `Catalog<Product>`. Callers that only read take `Catalog<? extends Product>` | `CatalogQueries.names` |
| Inherited method implements an interface | `Product` does not implement `Discountable`, but `Book` does, and it reuses `Product.listPrice()` | `Book`, `Gadget` |
| Anonymous class | The keypad flash sale. The rule has three abstract methods, so it cannot be a lambda | `PriceEngine` |
| Lambda | Each cart undo. `UndoAction` has one abstract method, which is the case a lambda is for | `Cart` |
| Inner class | A cart line belongs to one cart and can see that cart | `Cart.Line` |
| Inner iterator | Walk only the lines currently in the cart | `Cart.ActiveLineIterator` |
| Static nested class | An order line is a snapshot and does not need the order object; a dock job is the row locked for one ship call | `Order.Line`, `DockOrder.Job` |
| Local class | Receipt layout exists only while printing | `ReceiptPrinter` |
| Method reference | Sort, sum, and dock ordering | `Product::name`, `Product::listPrice`, `Product::id`, `Product::compareTo`, `Money::plus`, `Line::lineTotal`, `Ticket::sequence` |
| `Comparable` | Natural order: sku for products, amount for money, name for categories | `Product`, `Money`, `Category` |
| `Comparator` | Browse by name or by price, separate from sku order | `ProductComparators` |
| `TreeMap` | Stock counts for one shop snapshot, filled from the rows just loaded | `Inventory.snapshot` |
| `TreeSet` | Category names and tags for one request; a priced shelf in sku order for one deal | `CatalogService`, `PricedCatalog` |
| `LinkedHashSet` | Recently viewed skus for this browser, unique, oldest first, at most five | `RecentViews` |
| `PriorityQueue` | Built for one ship call from the unshipped jobs locked in that call: express before standard, then earlier checkouts. The board does not keep a queue field | `DockOrder` |
| `Queue` / `ArrayDeque` | Built for one send call from the unsent outbox rows locked in that call, oldest checkout first. The outbox does not keep a deque field | `MailOrder` |
| `Deque` as a stack | Undo last cart change (`push` / `pop`). This is the current replacement for `java.util.Stack` | `Cart` |
| `ConcurrentHashMap` | Sliding one-minute window of attempt times per shopper. `compute` replaces the window. The entry is the budget, not a stored order | `ShopperAttempts` |
| `Striped<Lock>` | Fixed set of reentrant locks. The same cart id always gets the same lock, held across the Redis read, change, and write | `CartService` |
| `Iterable` / `Iterator` | A shelf and a cart can be walked. Cart iterator `remove` is refused; undo is the way a line leaves | `Catalog`, `Cart` |
| Enum | Shipping speed and order status | `ShippingSpeed`, `OrderStatus` |
| Record | HTTP request and response bodies, next to the controller that owns them | `catalog.web`, `cart.web`, `order.web`, `shop.web` |
| Optional | Missing rows and empty queues | repositories, warehouse, mail room |
| Pattern switch | Map a shop product to its row, and a row back to the shop type. The shop type is sealed, so that switch is exhaustive. The entity classes are not sealed: Hibernate builds a proxy subclass, and a sealed entity cannot permit that proxy | `ProductMapper`, `ProductResponse` |

`java.util.Stack` extends `Vector`, synchronizes every call, and is kept in the JDK for old code. The undo history is a `Deque` used as a stack. Stock is the `stock` table. Checkout locks those rows with `PESSIMISTIC_WRITE` in sku order, checks every line, then decrements. A short line throws before any decrement, and the transaction rolls back. Two HTTP requests do not share a `Cart` instance, so `CartService` holds a Guava `Striped<Lock>` across the Redis read, the change, and the Redis write. The same cart id always hashes to the same stripe. The stripe count is fixed.

## Packages

```text
com.fgc.app                 Spring Boot entry point
com.fgc.app.common          Identity, repositories, errors, generic helpers
com.fgc.app.money           Money
com.fgc.app.catalog         Products, shelves, comparisons, Elasticsearch reindex
com.fgc.app.catalog.web     Catalog HTTP and its records
com.fgc.app.catalog.persistence   Product rows in Postgres, product documents in Elasticsearch
com.fgc.app.inventory       Stock rows in Postgres
com.fgc.app.pricing         Discount rules, the price engine, and deal ranking
com.fgc.app.cart            Cart, inner lines, undo stack
com.fgc.app.cart.web        Cart HTTP and its records
com.fgc.app.cart.persistence      Cart and undo commands in Redis
com.fgc.app.customer        Known emails, stored in Postgres
com.fgc.app.order           Orders, checkout template, queues, receipts
com.fgc.app.order.web       Checkout, warehouse, and outbox HTTP
com.fgc.app.order.persistence      Orders, fulfillment jobs, and the email outbox in Postgres
com.fgc.app.shop.web        Shop snapshot
com.fgc.app.web             ProblemDetail errors
com.fgc.app.config          Seed data
```

## Domain rules

- Money is USD with two decimal places. Prices are compared with `BigDecimal`, never `double`.
- A product's natural order is its sku (`Comparable<Product>`). Name and price sorts are comparators.
- A type variable cannot list `Comparable` a second time when its class bound already implements `Comparable<Product>`. Java calls that inheriting the same interface with different arguments. `PricedCatalog` and `biggestSavings` therefore use `T extends Product & Discountable & Shippable` (one class, two interfaces). `sortedNaturally` is the method whose only bound is `T extends Comparable<? super T>`, and the category menu uses it.
- `equals` / `hashCode` for a product use the sku, matching `compareTo`.
- Gift cards extend `Product` and are shippable, but they do not implement `Discountable`. `PricedCatalog` and `biggestSavings` reject them at compile time.
- Generics are invariant. `Catalog<Book>` cannot be passed where `Catalog<Product>` is required. Methods that only read a shelf take `Catalog<? extends Product>`, which accepts books, gadgets, and gift cards.
- The first matching discount rule wins. Book percent-off and the gadget flash sale do not overlap.
- Adding the same sku again increases quantity and pushes a new undo. Undo reverses one add.
- Stock is checked when adding to the cart and reserved for real at checkout. Reservation locks the stock rows in sku order, checks them, then decrements, inside the order transaction. Reservation is all-or-nothing: if the second line is short, the first line is not decremented.
- The cart stores the list price at the time of the add. Checkout discounts that captured price. Redis stores the command (`REMOVE` or `DECREASE`), and a lambda applies it. Lambdas are not written to Redis.
- Receipt text is printed at checkout by a local class and stored on the order. The outbox only remembers which order ids still need an email.
- Order status moves from `PLACED` to `SHIPPED` when that order's workflow ships it. `receiptSent` flips when the notification consumer has stored `ORDER_CONFIRMED`. The HTTP drain still ships or marks the next Postgres row, and that drain still builds the dock `PriorityQueue` and the mail `Queue` for that one call.

## HTTP API

All bodies are JSON. A created cart and a created order return `201` and a `Location` header. Errors use Spring's `ProblemDetail` (RFC 7807): `status`, `title`, and `detail`.

| Status | When |
| --- | --- |
| 400 | Bad email, bad sort, empty cart, nothing to undo, blank fields |
| 404 | Unknown sku, cart, order, or an empty queue |
| 409 | Not enough stock |

| Method | Path | What it does |
| --- | --- | --- |
| GET | `/api/shop` | Counts, stock, queue depths, known customers, list value of stock |
| GET | `/api/shelves` | Names on each shelf. One reader method accepts every shelf type |
| GET | `/api/categories` | Category names, A to Z |
| GET | `/api/tags` | Unique tags, A to Z |
| GET | `/api/products` | All products. Query: `sort` (`sku`, `name`, `price`), `maxPrice`, `tag` |
| GET | `/api/products/skus` | Every sku, sorted, collected through a wildcard |
| GET | `/api/products/recent` | Up to 5 recently viewed skus, oldest first |
| GET | `/api/products/{sku}` | One product. Records the view |
| GET | `/api/search?q=` | Product names matching the query, from Elasticsearch |
| GET | `/api/browse?from=` | Names from this point forward. Case-sensitive |
| GET | `/api/books` | Discountable books in sku order |
| GET | `/api/books/search?author=` | Books by that author |
| GET | `/api/gadgets` | Discountable gadgets in sku order |
| GET | `/api/gift-cards` | Gift cards by name. They use the single-bound sort |
| GET | `/api/deals/books` | Largest book savings |
| GET | `/api/deals/gadgets` | Largest gadget savings |
| POST | `/api/carts` | New empty cart |
| GET | `/api/carts/{id}` | Lines, sale price, merchandise total. Shipping is not included yet |
| POST | `/api/carts/{id}/items` | `{ "sku": "book-generics", "quantity": 1 }` |
| POST | `/api/carts/{id}/undo` | Undo the last add |
| POST | `/api/checkout` | `{ "cartId": "...", "email": "ada@example.com", "speed": "STANDARD" }` |
| GET | `/api/orders` | Orders in checkout order |
| GET | `/api/orders/{id}` | One order, including the printed receipt |
| POST | `/api/fulfillment/next` | Ship the next dock ticket |
| POST | `/api/outbox/next` | Send the next confirmation email |

`speed` is `STANDARD` or `EXPRESS`.

### A walk you can repeat

Browse the price order. The pocket guide is first and the keypad is last:

```text
GET /api/products?sort=price
```

Create a cart, add the pocket guide, add the lamp, undo the lamp, and check out standard shipping:

```text
POST /api/carts
POST /api/carts/{id}/items     { "sku": "book-structures", "quantity": 1 }
POST /api/carts/{id}/items     { "sku": "gadget-lamp", "quantity": 1 }
POST /api/carts/{id}/undo
POST /api/checkout             { "cartId": "{id}", "email": "ada@example.com", "speed": "STANDARD" }
```

That order's merchandise is 18.00 and its total is 22.00 with the 4.00 fee.

Place an express keypad order afterward. Then:

- The fulfillment workflow ships each order and the notification consumer sends the email and SMS.
- `POST /api/outbox/next` and `POST /api/fulfillment/next` return 404 once those rows are done.

## What Spring Boot is responsible for

Spring Boot starts the process, creates the services, injects constructors, maps HTTP to controller methods, and runs Liquibase. Hibernate maps the Postgres aggregates. Elasticsearch holds the product name index. Spring Security and the Okta starter perform the OAuth login. Spring Modulith checks module boundaries in the unit suite, using ArchUnit: no cycles, no use of another module's internal types, and only the dependencies declared on each module. Modulith's JDBC event publication registry is the transactional log for `OrderPlaced`, `PaymentAuthorized`, and `OrderShipped`. `spring-modulith-events-kafka` externalizes those events after commit. The registry schema is a Liquibase changeset copied from Modulith 2.0.4, so Modulith does not create the table itself.

Each controller and its records live in the feature they belong to (`catalog.web`, `cart.web`, `pricing.web`, `order.web`, `shop.web`). Shared error mapping lives in `com.fgc.app.web`. Controllers translate between JSON records and the shop types. They do not price carts or talk to the dock directly; `CheckoutService`, `Warehouse`, and `MailRoom` do that. Postgres work in checkout, shipping, and sending mail runs in a transaction. The Redis cart is written after that transaction commits.
