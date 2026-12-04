package com.fgc.app.order.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "authorization_cancel")
public class AuthorizationCancelEntity {

	@Id
	@Column(name = "charge_id", length = 64)
	private String chargeId;

	@Column(name = "requested_at")
	private Instant requestedAt;

	@Column(name = "cancelled_at")
	private Instant cancelledAt;

	protected AuthorizationCancelEntity() {
	}

	public AuthorizationCancelEntity(String chargeId, Instant requestedAt) {
		this.chargeId = chargeId;
		this.requestedAt = requestedAt;
	}

	public String getChargeId() {
		return chargeId;
	}

	public Instant getRequestedAt() {
		return requestedAt;
	}

	public Instant getCancelledAt() {
		return cancelledAt;
	}

	public void setCancelledAt(Instant cancelledAt) {
		this.cancelledAt = cancelledAt;
	}

}
