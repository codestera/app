package com.fgc.app.order.persistence;

import java.io.Serializable;
import java.util.Objects;

public class CheckoutClaimId implements Serializable {

	private String email;

	private String idempotencyKey;

	public CheckoutClaimId() {
	}

	public CheckoutClaimId(String email, String idempotencyKey) {
		this.email = email;
		this.idempotencyKey = idempotencyKey;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof CheckoutClaimId that)) {
			return false;
		}
		return Objects.equals(email, that.email) && Objects.equals(idempotencyKey, that.idempotencyKey);
	}

	@Override
	public int hashCode() {
		return Objects.hash(email, idempotencyKey);
	}

}
