package com.fgc.gateway;

import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.databind.json.JsonMapper;

/**
 * External acquirer. The first response for an idempotency key is the response
 * every later call with that key receives, including a card decline.
 */
@Service
public class Acquirer {

	private final GatewayAuthorizationRepository authorizations;
	private final TransactionTemplate transactions;
	private final JsonMapper json = JsonMapper.builder().build();

	public Acquirer(GatewayAuthorizationRepository authorizations, PlatformTransactionManager transactions) {
		this.authorizations = authorizations;
		this.transactions = new TransactionTemplate(transactions);
	}

	public Result authorize(String key, int amount, String currency, String paymentMethod) {
		if (key == null || key.isBlank() || key.length() > 255) {
			return error(400, "invalid_request_error", null, "Idempotency-Key is required");
		}
		if (amount <= 0 || currency == null || currency.isBlank() || paymentMethod == null || paymentMethod.isBlank()) {
			return error(400, "invalid_request_error", null, "amount, currency, and payment_method are required");
		}
		String unit = currency.toLowerCase();
		Optional<GatewayAuthorization> existing = authorizations.findByIdempotencyKey(key);
		if (existing.isPresent()) {
			return sameParameters(existing.get(), amount, unit, paymentMethod);
		}
		if (pan(paymentMethod) || !paymentMethod.startsWith("tok_")) {
			return error(400, "invalid_request_error", null, "payment_method must be a tok_ token");
		}
		boolean declined = "tok_decline".equals(paymentMethod);
		boolean action = "tok_requires_action".equals(paymentMethod);
		String id = "pi_" + UUID.randomUUID().toString().replace("-", "");
		int httpStatus = declined ? 402 : 200;
		String status = declined ? "requires_payment_method" : action ? "requires_action" : "requires_capture";
		String body = declined
				? json.writeValueAsString(new CardError(new ErrorBody("card_error", "card_declined", "The card was declined")))
				: json.writeValueAsString(new Intent(id, status, amount, unit));
		try {
			transactions.executeWithoutResult(tx -> authorizations.saveAndFlush(new GatewayAuthorization(id, key, amount,
					unit, paymentMethod, status, httpStatus, body)));
		}
		catch (DataIntegrityViolationException duplicate) {
			return sameParameters(authorizations.findByIdempotencyKey(key).orElseThrow(), amount, unit, paymentMethod);
		}
		return new Result(httpStatus, body);
	}

	public Result retrieve(String id) {
		GatewayAuthorization row = authorizations.findById(id)
				.orElseThrow(() -> new MissingAuthorization(id));
		return new Result(200, row.getBody());
	}

	public Result confirm(String id) {
		return transactions.execute(tx -> {
			GatewayAuthorization row = authorizations.lock(id)
					.orElseThrow(() -> new MissingAuthorization(id));
			if (!"requires_action".equals(row.getStatus())) {
				return new Result(row.getHttpStatus(), row.getBody());
			}
			row.setStatus("requires_capture");
			row.setHttpStatus(200);
			String body = json.writeValueAsString(new Intent(row.getId(), "requires_capture", row.getAmount(), row.getCurrency()));
			row.setBody(body);
			return new Result(200, body);
		});
	}

	public Result capture(String id) {
		return transactions.execute(tx -> {
			GatewayAuthorization row = authorizations.lock(id)
					.orElseThrow(() -> new MissingAuthorization(id));
			if ("canceled".equals(row.getStatus())) {
				return new Result(200, json.writeValueAsString(new Intent(row.getId(), "canceled", row.getAmount(), row.getCurrency())));
			}
			if (!"requires_capture".equals(row.getStatus()) && !"succeeded".equals(row.getStatus())) {
				return error(400, "invalid_request_error", null, "This authorization cannot be captured");
			}
			row.setStatus("succeeded");
			return new Result(200, json.writeValueAsString(new Intent(row.getId(), "succeeded", row.getAmount(), row.getCurrency())));
		});
	}

	public Result cancel(String id) {
		return transactions.execute(tx -> {
			GatewayAuthorization row = authorizations.lock(id)
					.orElseThrow(() -> new MissingAuthorization(id));
			if ("succeeded".equals(row.getStatus())) {
				return error(400, "invalid_request_error", null, "A captured authorization cannot be canceled");
			}
			row.setStatus("canceled");
			return new Result(200, json.writeValueAsString(new Intent(row.getId(), "canceled", row.getAmount(), row.getCurrency())));
		});
	}

	private Result sameParameters(GatewayAuthorization row, int amount, String currency, String paymentMethod) {
		if (row.getAmount() != amount || !row.getCurrency().equals(currency) || !row.getPaymentMethod().equals(paymentMethod)) {
			return error(400, "idempotency_error", null,
					"Keys for idempotent requests can only be used with the same parameters");
		}
		return new Result(row.getHttpStatus(), row.getBody());
	}

	private Result error(int status, String type, String code, String message) {
		return new Result(status, json.writeValueAsString(new CardError(new ErrorBody(type, code, message))));
	}

	private static boolean pan(String value) {
		return value.length() >= 13 && value.length() <= 19 && value.chars().allMatch(Character::isDigit);
	}

	public record Result(int status, String body) {
	}

	public record Intent(String id, String status, int amount, String currency) {
	}

	public record CardError(ErrorBody error) {
	}

	public record ErrorBody(String type, String code, String message) {
	}

	public static final class MissingAuthorization extends RuntimeException {

		public MissingAuthorization(String id) {
			super("Authorization " + id + " is missing");
		}

	}

}
