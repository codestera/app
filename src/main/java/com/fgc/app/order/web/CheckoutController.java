package com.fgc.app.order.web;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fgc.app.common.NotFoundException;
import com.fgc.app.order.CheckoutService;
import com.fgc.app.order.OrderBook;
import com.fgc.app.order.PlaceResult;
import com.fgc.app.order.ShipAddress;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

@RestController
@RequestMapping("/api")
public class CheckoutController {

	private final CheckoutService checkout;
	private final OrderBook orders;

	public CheckoutController(CheckoutService checkout, OrderBook orders) {
		this.checkout = checkout;
		this.orders = orders;
	}

	@PostMapping("/checkout")
	public ResponseEntity<OrderResponse> checkout(@RequestBody CheckoutRequest request,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
			@AuthenticationPrincipal OidcUser shopper) {
		if (request == null || request.cartId() == null || request.cartId().isBlank()) {
			throw new IllegalArgumentException("cartId is required");
		}
		if (shopper == null || shopper.getEmail() == null) {
			throw new IllegalArgumentException("Sign in before checkout");
		}
		if (request.shipTo() == null) {
			throw new IllegalArgumentException("A ship-to address is required");
		}
		PlaceResult placed = checkout.place(request.cartId(), request.email(), request.speed(), shopper.getEmail(),
				idempotencyKey, request.paymentToken(),
				new ShipAddress(request.shipTo().name(), request.shipTo().line1(), request.shipTo().city(),
						request.shipTo().region(), request.shipTo().postalCode(), request.phone()));
		OrderResponse order = OrderResponse.from(placed.order());
		if (placed.replayed()) {
			return ResponseEntity.ok(order);
		}
		return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order.asAuthorized());
	}

	@PostMapping("/payments/webhook")
	public OrderResponse paymentWebhook(@RequestBody PaymentWebhook webhook) {
		if (webhook == null || webhook.id() == null || webhook.id().isBlank()) {
			throw new IllegalArgumentException("id is required");
		}
		PlaceResult placed = checkout.completeAction(webhook.id());
		OrderResponse order = OrderResponse.from(placed.order());
		if (placed.replayed()) {
			return order;
		}
		return order.asAuthorized();
	}

	@GetMapping("/orders")
	public List<OrderResponse> orders() {
		return orders.placedOldestFirst().stream().map(OrderResponse::from).toList();
	}

	@GetMapping("/orders/{id}")
	public OrderResponse order(@PathVariable String id) {
		return orders.findById(id).map(OrderResponse::from)
				.orElseThrow(() -> new NotFoundException("Order " + id + " was not found"));
	}

}
