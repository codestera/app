package com.fgc.app.payment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.Semaphore;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fgc.app.common.IdempotencyException;
import com.fgc.app.common.PaymentDeclinedException;
import com.fgc.app.money.Money;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Calls the payment service over HTTP. One client is shared so connections are
 * reused. The connect timeout is 30 seconds and the response timeout is 80
 * seconds, the defaults published as {@code DEFAULT_CONNECT_TIMEOUT} and
 * {@code DEFAULT_READ_TIMEOUT} in Stripe's Java client. That client also
 * retries a connection failure, HTTP 500, and HTTP 503 twice
 * ({@code maxNetworkRetries}) and waits at least 500 milliseconds between
 * tries ({@code minNetworkRetriesDelay}). {@code Idempotency-Key} is the
 * header sent on every POST so a retry returns the first result.
 */
@Service
public class CardCharges {

	static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(30);
	static final Duration RESPONSE_TIMEOUT = Duration.ofSeconds(80);
	static final int MAX_NETWORK_RETRIES = 2;
	static final Duration MIN_NETWORK_RETRY_DELAY = Duration.ofMillis(500);

	/** Same bound as the ship worker: Hikari's default pool of 10. */
	private static final int PERMITS = 10;

	private final Semaphore permits = new Semaphore(PERMITS);

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
	private final JsonMapper json = JsonMapper.builder().build();
	private final MeterRegistry meters;
	private final Tracer tracer;
	private final Propagator propagator;
	private final String baseUrl;

	@Autowired
	public CardCharges(@Value("${corner.payment.base-url}") String baseUrl, MeterRegistry meters,
			ObjectProvider<Tracer> tracer, ObjectProvider<Propagator> propagator) {
		this.baseUrl = strip(baseUrl);
		this.meters = meters;
		this.tracer = tracer.getIfAvailable();
		this.propagator = propagator.getIfAvailable();
	}

	public CardCharges(String baseUrl) {
		this.baseUrl = strip(baseUrl);
		this.meters = new SimpleMeterRegistry();
		this.tracer = null;
		this.propagator = null;
	}

	private static String strip(String baseUrl) {
		return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
	}

	public Charge authorize(String idempotencyKey, Money amount, String token) {
		String attempt = idempotencyKey + ":" + token.trim();
		if (attempt.length() > 255) {
			throw new IllegalArgumentException("Idempotency-Key is too long");
		}
		JsonNode body = post("authorize", "/v1/payment_intents", attempt, Map.of(
				"amount", amount.minorUnits(),
				"currency", amount.currency().toLowerCase(),
				"payment_method", token,
				"capture_method", "manual"));
		return new Charge(required(body, "id"), required(body, "status"), amount);
	}

	public Charge capture(String chargeId) {
		JsonNode body = post("capture", "/v1/payment_intents/" + chargeId + "/capture", "capture:" + chargeId, null);
		return new Charge(required(body, "id"), required(body, "status"), money(body));
	}

	public Charge retrieve(String chargeId) {
		JsonNode body = get("retrieve", "/v1/payment_intents/" + chargeId);
		return new Charge(required(body, "id"), required(body, "status"), money(body));
	}

	public void cancel(String chargeId) {
		post("cancel", "/v1/payment_intents/" + chargeId + "/cancel", "cancel:" + chargeId, null);
	}

	private JsonNode get(String operation, String path) {
		return post(operation, path, null, null, true);
	}

	private JsonNode post(String operation, String path, String idempotencyKey, Object body) {
		return post(operation, path, idempotencyKey, body, false);
	}

	private JsonNode post(String operation, String path, String idempotencyKey, Object body, boolean read) {
		if (!permits.tryAcquire()) {
			throw new IllegalStateException("Payment workers are busy");
		}
		Timer.Sample sample = Timer.start(meters);
		boolean failed = true;
		String statusTag = "error";
		try {
			JsonNode result = exchange(path, idempotencyKey, body, read);
			failed = false;
			statusTag = "200";
			return result;
		}
		catch (PaymentDeclinedException declined) {
			failed = false;
			statusTag = "402";
			throw declined;
		}
		finally {
			permits.release();
			sample.stop(Timer.builder("payment.client")
					.tag("operation", operation)
					.tag("error", Boolean.toString(failed))
					.tag("status", statusTag)
					.register(meters));
		}
	}

	private JsonNode exchange(String path, String idempotencyKey, Object body, boolean read) {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
				.timeout(RESPONSE_TIMEOUT)
				.header("Content-Type", "application/json");
		if (idempotencyKey != null) {
			request.header("Idempotency-Key", idempotencyKey);
		}
		writeTrace(request);
		if (read) {
			request.GET();
		}
		else if (body == null) {
			request.POST(HttpRequest.BodyPublishers.noBody());
		}
		else {
			request.POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
		}
		HttpRequest call = request.build();
		IOException lastFailure = null;
		for (int attempt = 0; attempt <= MAX_NETWORK_RETRIES; attempt++) {
			if (attempt > 0) {
				pause();
			}
			try {
				HttpResponse<String> response = http.send(call, HttpResponse.BodyHandlers.ofString());
				int status = response.statusCode();
				if ((status == 500 || status == 503) && attempt < MAX_NETWORK_RETRIES) {
					continue;
				}
				if (status >= 400) {
					throw failure(status, response.body());
				}
				return json.readTree(response.body());
			}
			catch (IOException failure) {
				lastFailure = failure;
			}
			catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException("Payment call was interrupted", interrupted);
			}
		}
		throw new UncheckedIOException(lastFailure);
	}

	private void writeTrace(HttpRequest.Builder request) {
		if (tracer == null || propagator == null || tracer.currentTraceContext().context() == null) {
			return;
		}
		propagator.inject(tracer.currentTraceContext().context(), request, HttpRequest.Builder::header);
	}

	private static void pause() {
		try {
			Thread.sleep(MIN_NETWORK_RETRY_DELAY);
		}
		catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Payment call was interrupted", interrupted);
		}
	}

	private RuntimeException failure(int status, String errorBody) {
		JsonNode error = json.readTree(errorBody == null || errorBody.isBlank() ? "{}" : errorBody).path("error");
		String message = error.path("message").asString();
		if (message == null || message.isBlank()) {
			message = "Payment service returned " + status;
		}
		if (status == 402) {
			return new PaymentDeclinedException(message);
		}
		if ("idempotency_error".equals(error.path("type").asString())) {
			return new IdempotencyException(message);
		}
		return new IllegalStateException(message);
	}

	private static String required(JsonNode body, String field) {
		String value = body.path(field).asString();
		if (value == null || value.isBlank()) {
			throw new IllegalStateException("Payment service response is missing " + field);
		}
		return value;
	}

	private static Money money(JsonNode body) {
		return Money.usd(new BigDecimal(body.path("amount").asInt()).movePointLeft(2));
	}

}
