package com.fgc.app.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.fgc.app.common.PaymentDeclinedException;
import com.fgc.app.money.Money;
import com.sun.net.httpserver.HttpServer;

class CardChargesTest {

	@Test
	void aServerErrorIsRetriedThenTheAuthorizationIsKept() throws Exception {
		AtomicInteger calls = new AtomicInteger();
		HttpServer server = server(exchange -> {
			int call = calls.incrementAndGet();
			if (!"cart:1:tok_visa".equals(exchange.getRequestHeaders().getFirst("Idempotency-Key"))) {
				throw new IllegalStateException("missing idempotency key");
			}
			if (call == 1) {
				respond(exchange, 500, "{}");
				return;
			}
			respond(exchange, 200, "{\"id\":\"pi_1\",\"status\":\"requires_capture\",\"amount\":2200}");
		});
		try {
			CardCharges charges = new CardCharges("http://127.0.0.1:" + server.getAddress().getPort());
			Charge charge = charges.authorize("cart:1", Money.usd("22.00"), "tok_visa");
			assertEquals("pi_1", charge.id());
			assertEquals("requires_capture", charge.status());
			assertEquals(2, calls.get());
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	void aDeclineIsNotRetried() throws Exception {
		AtomicInteger calls = new AtomicInteger();
		HttpServer server = server(exchange -> {
			calls.incrementAndGet();
			respond(exchange, 402, "{\"error\":{\"type\":\"card_error\",\"message\":\"The card was declined\"}}");
		});
		try {
			CardCharges charges = new CardCharges("http://127.0.0.1:" + server.getAddress().getPort());
			assertThrows(PaymentDeclinedException.class,
					() -> charges.authorize("cart:1", Money.usd("22.00"), "tok_decline"));
			assertEquals(1, calls.get());
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	void anActionRequiredAuthorizationIsReturned() throws Exception {
		HttpServer server = server(exchange -> respond(exchange, 200,
				"{\"id\":\"pi_act\",\"status\":\"requires_action\",\"amount\":2200}"));
		try {
			CardCharges charges = new CardCharges("http://127.0.0.1:" + server.getAddress().getPort());
			Charge charge = charges.authorize("cart:1", Money.usd("22.00"), "tok_requires_action");
			assertEquals("pi_act", charge.id());
			assertEquals("requires_action", charge.status());
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	void theEleventhPaymentCallFailsWhileTenAreInFlight() throws Exception {
		CountDownLatch holding = new CountDownLatch(10);
		CountDownLatch release = new CountDownLatch(1);
		HttpServer server = server(exchange -> {
			holding.countDown();
			try {
				release.await();
			}
			catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
			}
			respond(exchange, 200, "{\"id\":\"pi_1\",\"status\":\"requires_capture\",\"amount\":2200}");
		});
		CardCharges charges = new CardCharges("http://127.0.0.1:" + server.getAddress().getPort());
		List<Thread> calls = new ArrayList<>();
		try {
			for (int i = 0; i < 10; i++) {
				Thread call = new Thread(() -> charges.authorize("cart:1", Money.usd("22.00"), "tok_visa"));
				call.start();
				calls.add(call);
			}
			if (!holding.await(10, TimeUnit.SECONDS)) {
				throw new AssertionError("payment calls did not start");
			}
			assertThrows(IllegalStateException.class,
					() -> charges.authorize("cart:1", Money.usd("22.00"), "tok_visa"));
		}
		finally {
			release.countDown();
			for (Thread call : calls) {
				call.join();
			}
			server.stop(0);
		}
	}

	private static HttpServer server(com.sun.net.httpserver.HttpHandler handler) throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/v1/payment_intents", exchange -> {
			exchange.getRequestBody().readAllBytes();
			handler.handle(exchange);
		});
		server.setExecutor(Executors.newCachedThreadPool());
		server.start();
		return server;
	}

	private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		exchange.sendResponseHeaders(status, bytes.length);
		try (OutputStream out = exchange.getResponseBody()) {
			out.write(bytes);
		}
	}

}
