package com.fgc.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.fgc.app.inventory.persistence.StockRepository;
import com.jayway.jsonpath.JsonPath;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;

import com.fgc.app.notification.persistence.NotificationRepository;
import com.fgc.app.order.persistence.FulfillmentJobRepository;
import com.fgc.app.order.persistence.OutboxRepository;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class ShopFlowTest {

	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");
	static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);
	static final ElasticsearchContainer ELASTIC = new ElasticsearchContainer(
			"docker.elastic.co/elasticsearch/elasticsearch:9.2.8")
			.withEnv("xpack.security.enabled", "false")
			.withEnv("ES_JAVA_OPTS", "-Xms512m -Xmx512m")
			.withStartupTimeout(Duration.ofMinutes(6));
	static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka-native:4.1.1")
			.withEnv("KAFKA_NUM_PARTITIONS", "3");
	static final GenericContainer<?> TEMPORAL = new GenericContainer<>(
			"temporalio/temporal@sha256:ad4c82c97bd12b417d1ea942610dbcd511afb250c4d5ed26c694009533df447e")
			.withCommand("server", "start-dev", "--ip", "0.0.0.0", "--headless")
			.withExposedPorts(7233)
			.waitingFor(Wait.forListeningPort())
			.withStartupTimeout(Duration.ofMinutes(3));
	static final OidcStub OIDC = OidcStub.start();
	static int gatewayPort;

	static {
		POSTGRES.start();
		REDIS.start();
		ELASTIC.start();
		KAFKA.start();
		TEMPORAL.start();
		startPaymentService();
	}

	private static void startPaymentService() {
		try (ServerSocket socket = new ServerSocket(0)) {
			gatewayPort = socket.getLocalPort();
		}
		catch (IOException failure) {
			throw new IllegalStateException("Payment service port was not available", failure);
		}
		String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
		String jar = System.getProperty("corner.payment.jar");
		if (jar == null || jar.isBlank()) {
			throw new IllegalStateException("corner.payment.jar is not set");
		}
		try {
			Process payment = new ProcessBuilder(java, "-jar", jar, "--server.port=" + gatewayPort,
					"--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
					"--spring.datasource.username=" + POSTGRES.getUsername(),
					"--spring.datasource.password=" + POSTGRES.getPassword())
					.inheritIO()
					.start();
			Runtime.getRuntime().addShutdownHook(new Thread(payment::destroy));
			long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
			while (System.nanoTime() < deadline) {
				if (!payment.isAlive()) {
					throw new IllegalStateException("Payment service exited");
				}
				try (Socket probe = new Socket()) {
					probe.connect(new InetSocketAddress("127.0.0.1", gatewayPort), 200);
					return;
				}
				catch (IOException notReady) {
					Thread.sleep(200);
				}
			}
		}
		catch (IOException failure) {
			throw new IllegalStateException("Payment service did not start", failure);
		}
		catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Payment service did not start", interrupted);
		}
		throw new IllegalStateException("Payment service did not start");
	}

	@DynamicPropertySource
	static void containers(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
		registry.add("spring.data.redis.host", REDIS::getHost);
		registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
		registry.add("spring.elasticsearch.uris", () -> "http://" + ELASTIC.getHttpHostAddress());
		registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
		registry.add("corner.temporal.address", () -> TEMPORAL.getHost() + ":" + TEMPORAL.getMappedPort(7233));
		registry.add("corner.payment.base-url", () -> "http://127.0.0.1:" + gatewayPort);
		registry.add("okta.oauth2.issuer", OIDC::issuer);
	}

	@LocalServerPort
	private int port;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private StockRepository stocks;

	@Autowired
	private FulfillmentJobRepository jobs;

	@Autowired
	private OutboxRepository receipts;

	@Autowired
	private NotificationRepository notices;

	@Test
	void shopsFromBrowseThroughExpressShipping() throws Exception {
		mvc.perform(get("/api/shop")).andExpect(status().isOk())
				.andExpect(jsonPath("$.productCount").value(6))
				.andExpect(jsonPath("$.categoryCount").value(3))
				.andExpect(jsonPath("$.stockValue").value("1115.00 USD"))
				.andExpect(jsonPath("$.categories[0]").value("Books"))
				.andExpect(jsonPath("$.knownCustomers").value(0));

		mvc.perform(get("/api/products").param("sort", "price")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].sku").value("book-structures"))
				.andExpect(jsonPath("$[5].sku").value("gadget-keypad"));
		mvc.perform(get("/api/search").param("q", "Spring")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].sku").value("book-spring"));
		mvc.perform(get("/api/books")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].sku").value("book-generics"))
				.andExpect(jsonPath("$[2].sku").value("book-structures"));
		mvc.perform(get("/api/shelves")).andExpect(status().isOk())
				.andExpect(jsonPath("$.books[1]").value("Java Generics in Practice"));
		mvc.perform(get("/api/deals/books")).andExpect(status().isOk())
				.andExpect(jsonPath("$.sku").value("book-generics"))
				.andExpect(jsonPath("$.savings").value("4.20 USD"));
		mvc.perform(get("/api/deals/gadgets")).andExpect(status().isOk())
				.andExpect(jsonPath("$.sku").value("gadget-keypad"));
		mvc.perform(get("/api/browse").param("from", "S")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Spring Boot Field Notes"));

		Shopper shopper = Shopper.login(port);
		Reply card = shopper.get("/api/products/card-25").expect(200);
		assertEquals(Boolean.TRUE, card.path("$.envelope"));
		assertTrue(card.<String>path("$.details").contains("Not discountable"));
		shopper.get("/api/products/book-generics").expect(200);
		Reply recent = shopper.get("/api/products/recent").expect(200);
		assertEquals("card-25", recent.path("$[0]"));
		assertEquals("book-generics", recent.path("$[1]"));

		shopper.post("/api/carts/missing/items", "{\"sku\":\"card-25\",\"quantity\":6}").expect(404);

		String cartId = shopper.post("/api/carts", null).expect(201).path("$.id");
		shopper.post("/api/carts/" + cartId + "/items", "{\"sku\":\"card-25\",\"quantity\":6}").expect(409);
		assertEquals(5L, stocks.onHand("card-25"));

		shopper.post("/api/carts/" + cartId + "/items", "{\"sku\":\"book-structures\",\"quantity\":1}").expect(200);
		shopper.post("/api/carts/" + cartId + "/items", "{\"sku\":\"gadget-lamp\",\"quantity\":1}").expect(200);
		Reply undone = shopper.post("/api/carts/" + cartId + "/undo", null).expect(200);
		assertEquals(1, undone.<Integer>path("$.lines.length()"));
		assertEquals("18.00 USD", undone.path("$.merchandiseTotal"));

		shopper.post("/api/checkout", checkoutBody(cartId, "Ada@Example.com", "STANDARD", "tok_decline")).expect(402);
		assertEquals(5L, stocks.onHand("book-structures"));
		assertEquals(1, shopper.get("/api/carts/" + cartId).expect(200).<Integer>path("$.lines.length()"));

		Reply standard = shopper.post("/api/checkout", checkoutBody(cartId, "Ada@Example.com", "STANDARD", "tok_visa"))
				.expect(201);
		assertEquals("ada@example.com", standard.path("$.email"));
		assertEquals("22.00 USD", standard.path("$.total"));
		assertEquals("AUTHORIZED", standard.path("$.paymentStatus"));
		String standardId = standard.path("$.id");
		Reply replayed = shopper.post("/api/checkout", checkoutBody(cartId, "Ada@Example.com", "STANDARD", "tok_visa"))
				.expect(200);
		assertEquals(standardId, replayed.path("$.id"));
		assertEquals(4L, stocks.onHand("book-structures"));
		String receipt = standard.path("$.receipt");
		assertTrue(receipt.contains("CORNER SHELF"));
		assertTrue(receipt.contains("Data Structures Pocket Guide"));

		String expressCartId = shopper.post("/api/carts", null).expect(201).path("$.id");
		shopper.post("/api/carts/" + expressCartId + "/items", "{\"sku\":\"gadget-keypad\",\"quantity\":1}").expect(200);
		Reply express = shopper
				.post("/api/checkout", checkoutBody(expressCartId, "ada@example.com", "EXPRESS", "tok_visa"), "keypad-once")
				.expect(201);
		assertEquals("86.00 USD", express.path("$.total"));
		assertEquals("AUTHORIZED", express.path("$.paymentStatus"));
		String expressId = express.path("$.id");
		Reply expressAgain = shopper
				.post("/api/checkout", checkoutBody(expressCartId, "ada@example.com", "EXPRESS", "tok_visa"), "keypad-once")
				.expect(200);
		assertEquals(expressId, expressAgain.path("$.id"));
		shopper.post("/api/checkout", checkoutBody("other-cart", "ada@example.com", "EXPRESS", "tok_visa"), "keypad-once")
				.expect(409);
		assertEquals(4L, stocks.onHand("gadget-keypad"));
		List<String> placed = orderPlacedKeys();
		assertEquals(2, placed.size());
		assertEquals(1, java.util.Collections.frequency(placed, standardId));
		assertEquals(1, java.util.Collections.frequency(placed, expressId));

		assertEquals(4L, stocks.onHand("book-structures"));
		assertEquals(4L, stocks.onHand("gadget-keypad"));
		assertEquals(5L, stocks.onHand("gadget-lamp"));

		mvc.perform(get("/api/shop")).andExpect(status().isOk())
				.andExpect(jsonPath("$.knownCustomers").value(1));

		awaitFulfilled(shopper, standardId, expressId);
		assertTrue(jobs.findById(expressId).orElseThrow().getShippedAt() != null);
		assertTrue(jobs.findById(standardId).orElseThrow().getShippedAt() != null);
		assertTrue(receipts.findById(standardId).orElseThrow().getSentAt() != null);
		assertTrue(receipts.findById(expressId).orElseThrow().getSentAt() != null);
		assertEquals(2, notices.countByOrderIdAndChannel(standardId, "EMAIL"));
		assertEquals(2, notices.countByOrderIdAndChannel(standardId, "SMS"));
		assertEquals(2, notices.countByOrderIdAndChannel(expressId, "EMAIL"));
		assertEquals(2, notices.countByOrderIdAndChannel(expressId, "SMS"));
		mvc.perform(get("/api/shop")).andExpect(status().isOk())
				.andExpect(jsonPath("$.knownCustomers").value(1))
				.andExpect(jsonPath("$.waitingToShip").value(0))
				.andExpect(jsonPath("$.waitingReceipts").value(0));
		shopper.post("/api/fulfillment/next", null).expect(404);
		shopper.post("/api/outbox/next", null).expect(404);
		shopper.post("/api/cancellations/next", null).expect(404);

		String raceCart = shopper.post("/api/carts", null).expect(201).path("$.id");
		ExecutorService pool = Executors.newFixedThreadPool(2);
		CountDownLatch start = new CountDownLatch(1);
		Future<?> first = pool.submit(() -> add(shopper, raceCart, start));
		Future<?> second = pool.submit(() -> add(shopper, raceCart, start));
		start.countDown();
		first.get();
		second.get();
		pool.shutdown();
		assertEquals(2, shopper.get("/api/carts/" + raceCart).expect(200).<Integer>path("$.lines[0].quantity"));
	}

	private void awaitFulfilled(Shopper shopper, String... orderIds) throws Exception {
		long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
		while (System.nanoTime() < deadline) {
			boolean done = true;
			for (String id : orderIds) {
				Reply order = shopper.get("/api/orders/" + id);
				if (order.status() != 200) {
					done = false;
					break;
				}
				Object tracking = order.path("$.trackingNumber");
				if (!"SHIPPED".equals(order.path("$.status")) || !"CAPTURED".equals(order.path("$.paymentStatus"))
						|| !Boolean.TRUE.equals(order.path("$.receiptSent"))
						|| !(tracking instanceof String value) || !value.startsWith("CS")
						|| notices.countByOrderIdAndChannel(id, "EMAIL") < 2
						|| notices.countByOrderIdAndChannel(id, "SMS") < 2) {
					done = false;
					break;
				}
			}
			if (done) {
				return;
			}
			Thread.sleep(200);
		}
		StringBuilder detail = new StringBuilder("Fulfillment desk did not finish");
		for (String id : orderIds) {
			Reply order = shopper.get("/api/orders/" + id);
			detail.append('\n').append(id).append(' ').append(order.body())
					.append(" email=").append(notices.countByOrderIdAndChannel(id, "EMAIL"))
					.append(" sms=").append(notices.countByOrderIdAndChannel(id, "SMS"));
		}
		throw new AssertionError(detail.toString());
	}

	private static String checkoutBody(String cartId, String email, String speed, String token) {
		return "{\"cartId\":\"" + cartId + "\",\"email\":\"" + email + "\",\"speed\":\"" + speed
				+ "\",\"paymentToken\":\"" + token
				+ "\",\"phone\":\"+15551212000\",\"shipTo\":{\"name\":\"Ada Lovelace\",\"line1\":\"1 Shelf Street\",\"city\":\"Austin\",\"region\":\"TX\",\"postalCode\":\"78701\"}}";
	}

	private static List<String> orderPlacedKeys() {
		Properties properties = new Properties();
		properties.setProperty(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
		properties.setProperty(ConsumerConfig.GROUP_ID_CONFIG, "shop-flow");
		properties.setProperty(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
		properties.setProperty(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
		properties.setProperty(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
		List<String> keys = new ArrayList<>();
		try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(properties)) {
			consumer.subscribe(List.of("order.OrderPlaced"));
			long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
			while (keys.size() < 2 && System.nanoTime() < deadline) {
				for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
					keys.add(record.key());
					assertTrue(record.value().contains(record.key()));
				}
			}
		}
		return keys;
	}

	private void add(Shopper shopper, String cartId, CountDownLatch start) {
		try {
			start.await();
			shopper.post("/api/carts/" + cartId + "/items", "{\"sku\":\"book-spring\",\"quantity\":1}").expect(200);
		}
		catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}

	private record Reply(int status, String body) {

		private Reply expect(int expected) {
			assertEquals(expected, status, body);
			return this;
		}

		private <T> T path(String expression) {
			return JsonPath.read(body, expression);
		}

	}

	private static final class Shopper {

		private final HttpClient client;
		private final CookieManager cookies;
		private final int port;

		private Shopper(HttpClient client, CookieManager cookies, int port) {
			this.client = client;
			this.cookies = cookies;
			this.port = port;
		}

		private static Shopper login(int port) throws Exception {
			CookieManager cookies = new CookieManager();
			HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).followRedirects(HttpClient.Redirect.ALWAYS).build();
			HttpResponse<String> response = client.send(
					HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/oauth2/authorization/okta")).GET().build(),
					HttpResponse.BodyHandlers.ofString());
			if (!"/".equals(response.uri().getPath())) {
				throw new IllegalStateException("Login finished at " + response.uri() + " with " + response.statusCode() + ": "
						+ response.body());
			}
			return new Shopper(client, cookies, port);
		}

		private Reply get(String path) throws Exception {
			HttpResponse<String> response = client.send(HttpRequest.newBuilder(uri(path)).GET().build(),
					HttpResponse.BodyHandlers.ofString());
			return new Reply(response.statusCode(), response.body());
		}

		private Reply post(String path, String json) throws Exception {
			return post(path, json, null);
		}

		private Reply post(String path, String json, String idempotencyKey) throws Exception {
			HttpRequest.Builder request = HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json");
			if (idempotencyKey != null) {
				request.header("Idempotency-Key", idempotencyKey);
			}
			String csrf = value(cookies, "XSRF-TOKEN");
			if (csrf != null) {
				request.header("X-XSRF-TOKEN", csrf);
			}
			request.POST(json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
			HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
			return new Reply(response.statusCode(), response.body());
		}

		private URI uri(String path) {
			return URI.create("http://127.0.0.1:" + port + path);
		}

		private static String value(CookieManager cookies, String name) {
			String found = null;
			for (HttpCookie cookie : cookies.getCookieStore().getCookies()) {
				if (cookie.getName().equals(name)) {
					found = cookie.getValue();
				}
			}
			return found;
		}

	}

}
