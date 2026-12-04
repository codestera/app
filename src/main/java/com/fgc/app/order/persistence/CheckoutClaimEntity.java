package com.fgc.app.order.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "checkout_claim")
@IdClass(CheckoutClaimId.class)
public class CheckoutClaimEntity {

	@Id
	@Column(length = 200)
	private String email;

	@Id
	@Column(name = "idempotency_key", length = 200)
	private String idempotencyKey;

	@Column(name = "cart_id", length = 64)
	private String cartId;

	@Column(length = 16)
	private String speed;

	@Column(name = "order_id", length = 36)
	private String orderId;

	protected CheckoutClaimEntity() {
	}

	public CheckoutClaimEntity(String email, String idempotencyKey, String cartId, String speed, String orderId) {
		this.email = email;
		this.idempotencyKey = idempotencyKey;
		this.cartId = cartId;
		this.speed = speed;
		this.orderId = orderId;
	}

	public String getEmail() {
		return email;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public String getCartId() {
		return cartId;
	}

	public String getSpeed() {
		return speed;
	}

	public String getOrderId() {
		return orderId;
	}

}
