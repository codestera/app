package com.fgc.app.order;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fgc.app.common.IdempotencyException;
import com.fgc.app.order.persistence.CheckoutClaimEntity;
import com.fgc.app.order.persistence.CheckoutClaimId;
import com.fgc.app.order.persistence.CheckoutClaimRepository;

/**
 * The checkout effect is recorded here before stock is reserved, in the same
 * database transaction. A second request with the same shopper and key finds
 * the row and does not reserve again.
 */
@Service
public class CheckoutClaims {

	private final CheckoutClaimRepository claims;
	private final OrderBook orders;

	public CheckoutClaims(CheckoutClaimRepository claims, OrderBook orders) {
		this.claims = claims;
		this.orders = orders;
	}

	public Optional<Order> replay(String email, String key, String cartId, ShippingSpeed speed) {
		return claims.findByEmailAndIdempotencyKey(email, key).map(row -> {
			if (!row.getCartId().equals(cartId) || !row.getSpeed().equals(speed.name())) {
				throw new IdempotencyException("This idempotency key was already used for a different checkout");
			}
			return orders.findById(row.getOrderId())
					.orElseThrow(() -> new IllegalStateException("Claimed order " + row.getOrderId() + " is missing"));
		});
	}

	/** Flushed immediately so a duplicate key fails before stock is locked. */
	public void hold(String email, String key, String cartId, String speed, String orderId) {
		claims.saveAndFlush(new CheckoutClaimEntity(email, key, cartId, speed, orderId));
	}

	public Optional<String> keyFor(String orderId) {
		return claims.findByOrderId(orderId).map(CheckoutClaimEntity::getIdempotencyKey);
	}

	public void drop(String email, String key) {
		claims.deleteById(new CheckoutClaimId(email, key));
	}

}
