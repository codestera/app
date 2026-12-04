package com.fgc.app.order;

import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.fgc.app.common.ActionRequiredException;
import com.fgc.app.common.SaleLog;
import com.fgc.app.cart.Cart;
import com.fgc.app.cart.CartService;
import com.fgc.app.common.NotFoundException;
import com.fgc.app.common.ShopperAttempts;
import com.fgc.app.customer.CustomerDirectory;
import com.fgc.app.money.Money;
import com.fgc.app.payment.CardCharges;
import com.fgc.app.payment.CardTokens;
import com.fgc.app.payment.Charge;

@Service
public class CheckoutService {

	private final CartService carts;
	private final CustomerDirectory customers;
	private final ShopperAttempts attempts;
	private final CheckoutClaims claims;
	private final CardCharges charges;
	private final AuthorizationCancels cancels;
	private final PendingCheckouts pending;
	private final StandardOrderProcessor standard;
	private final ExpressOrderProcessor express;
	private final TransactionTemplate transactions;

	public CheckoutService(CartService carts, CustomerDirectory customers, ShopperAttempts attempts,
			CheckoutClaims claims, CardCharges charges, AuthorizationCancels cancels, PendingCheckouts pending,
			StandardOrderProcessor standard,
			ExpressOrderProcessor express, PlatformTransactionManager transactions) {
		this.carts = carts;
		this.customers = customers;
		this.attempts = attempts;
		this.claims = claims;
		this.charges = charges;
		this.cancels = cancels;
		this.pending = pending;
		this.standard = standard;
		this.express = express;
		this.transactions = new TransactionTemplate(transactions);
	}

	public PlaceResult place(String cartId, String email, ShippingSpeed speed, String signedInEmail, String idempotencyKey,
			String paymentToken, ShipAddress destination) {
		if (speed == null) {
			throw new IllegalArgumentException("Shipping speed is required");
		}
		String normalized = customers.normalize(email);
		String signedIn = customers.normalize(signedInEmail);
		if (!normalized.equals(signedIn)) {
			throw new IllegalArgumentException("Email must match the signed-in shopper");
		}
		String key = key(idempotencyKey, cartId);
		return claims.replay(normalized, key, cartId, speed)
				.map(order -> new PlaceResult(order, true))
				.orElseGet(() -> placeNew(cartId, normalized, speed, key, paymentToken, destination));
	}

	private PlaceResult placeNew(String cartId, String email, ShippingSpeed speed, String key, String paymentToken,
			ShipAddress destination) {
		attempts.checkout(email);
		CardTokens.requireShape(paymentToken);
		OrderProcessor processor = switch (speed) {
			case STANDARD -> standard;
			case EXPRESS -> express;
		};
		Cart preview = carts.require(cartId);
		OrderProcessor.Prepared prepared = processor.prepare(preview);
		carts.update(cartId, cart -> {
			if (!prepared.captured().equals(cart.capture())) {
				throw new IllegalArgumentException("Cart changed during checkout. Please try again.");
			}
			return cart;
		});
		Money total = processor.total(prepared.lines());
		Charge charge = charges.authorize(key, total, paymentToken);
		SaleLog.charge(charge.id());
		try {
			if ("requires_action".equals(charge.status())) {
				pending.hold(charge.id(), email, key, cartId, speed, paymentToken, destination, prepared.lines());
				throw new ActionRequiredException(charge.id());
			}
			String orderId = UUID.randomUUID().toString();
			SaleLog.order(orderId);
			Order order = transactions.execute(status -> processor.placeOrder(orderId, email, key, cartId, prepared.lines(),
					paymentToken, destination, charge.id()));
			clear(cartId);
			return new PlaceResult(order, false);
		}
		catch (ActionRequiredException action) {
			throw action;
		}
		catch (DataIntegrityViolationException conflict) {
			Optional<Order> existing = claims.replay(email, key, cartId, speed);
			if (existing.isEmpty()) {
				cancels.release(charge.id());
				throw conflict;
			}
			return new PlaceResult(existing.get(), true);
		}
		catch (RuntimeException failure) {
			if (claims.replay(email, key, cartId, speed).isEmpty()) {
				cancels.release(charge.id());
			}
			throw failure;
		}
		finally {
			SaleLog.clear();
		}
	}

	public PlaceResult completeAction(String chargeId) {
		com.fgc.app.payment.Charge charge = charges.retrieve(chargeId);
		if (!"requires_capture".equals(charge.status())) {
			throw new IllegalStateException("The card challenge is not finished");
		}
		PendingCheckouts.Held held = pending.require(chargeId);
		SaleLog.charge(chargeId);
		try {
			Optional<Order> existing = claims.replay(held.email(), held.idempotencyKey(), held.cartId(), held.speed());
			if (existing.isPresent()) {
				pending.done(chargeId);
				return new PlaceResult(existing.get(), true);
			}
			OrderProcessor processor = switch (held.speed()) {
				case STANDARD -> standard;
				case EXPRESS -> express;
			};
			String orderId = java.util.UUID.randomUUID().toString();
			SaleLog.order(orderId);
			Order order = transactions.execute(status -> processor.placeOrder(orderId, held.email(), held.idempotencyKey(),
					held.cartId(), held.lines(), held.token(), held.destination(), chargeId));
			clear(held.cartId());
			pending.done(chargeId);
			return new PlaceResult(order, false);
		}
		catch (RuntimeException failure) {
			if (claims.replay(held.email(), held.idempotencyKey(), held.cartId(), held.speed()).isEmpty()) {
				cancels.release(chargeId);
			}
			throw failure;
		}
		finally {
			SaleLog.clear();
		}
	}

	private void clear(String cartId) {
		try {
			carts.finishCheckout(cartId, cart -> {
				cart.clear();
				return null;
			});
		}
		catch (NotFoundException alreadyCleared) {
			// The request that won the claim already removed the cart.
		}
	}

	private static String key(String header, String cartId) {
		if (header == null || header.isBlank()) {
			return "cart:" + cartId;
		}
		String value = header.trim();
		if (value.length() > 200) {
			throw new IllegalArgumentException("Idempotency-Key is too long");
		}
		return value;
	}

}
