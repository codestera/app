package com.fgc.gateway;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

@RestController
public class PaymentIntents {

	private final Acquirer acquirer;

	public PaymentIntents(Acquirer acquirer) {
		this.acquirer = acquirer;
	}

	@PostMapping("/v1/payment_intents")
	ResponseEntity<String> create(@RequestHeader(value = "Idempotency-Key", required = false) String key,
			@RequestBody CreateRequest request) {
		Acquirer.Result result = acquirer.authorize(key, request.amount(), request.currency(), request.paymentMethod());
		return json(result);
	}

	@GetMapping("/v1/payment_intents/{id}")
	ResponseEntity<String> retrieve(@PathVariable String id) {
		return json(acquirer.retrieve(id));
	}

	@PostMapping("/v1/payment_intents/{id}/confirm")
	ResponseEntity<String> confirm(@PathVariable String id) {
		return json(acquirer.confirm(id));
	}

	@PostMapping("/v1/payment_intents/{id}/capture")
	ResponseEntity<String> capture(@PathVariable String id) {
		return json(acquirer.capture(id));
	}

	@PostMapping("/v1/payment_intents/{id}/cancel")
	ResponseEntity<String> cancel(@PathVariable String id) {
		return json(acquirer.cancel(id));
	}

	@ExceptionHandler(Acquirer.MissingAuthorization.class)
	ResponseEntity<String> missing(Acquirer.MissingAuthorization exception) {
		return ResponseEntity.status(404)
				.contentType(MediaType.APPLICATION_JSON)
				.body("{\"error\":{\"type\":\"invalid_request_error\",\"message\":\"" + exception.getMessage() + "\"}}");
	}

	private static ResponseEntity<String> json(Acquirer.Result result) {
		return ResponseEntity.status(result.status()).contentType(MediaType.APPLICATION_JSON).body(result.body());
	}

	@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
	public record CreateRequest(int amount, String currency, String paymentMethod, String captureMethod) {
	}

}
