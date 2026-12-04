package com.fgc.gateway;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "gateway_authorization")
public class GatewayAuthorization {

	@Id
	@Column(length = 64)
	private String id;

	@Column(name = "idempotency_key", length = 255)
	private String idempotencyKey;

	private int amount;

	@Column(length = 3)
	private String currency;

	@Column(name = "payment_method", length = 200)
	private String paymentMethod;

	@Column(length = 32)
	private String status;

	@Column(name = "http_status")
	private int httpStatus;

	@Column(columnDefinition = "text")
	private String body;

	protected GatewayAuthorization() {
	}

	public GatewayAuthorization(String id, String idempotencyKey, int amount, String currency, String paymentMethod,
			String status, int httpStatus, String body) {
		this.id = id;
		this.idempotencyKey = idempotencyKey;
		this.amount = amount;
		this.currency = currency;
		this.paymentMethod = paymentMethod;
		this.status = status;
		this.httpStatus = httpStatus;
		this.body = body;
	}

	public String getId() {
		return id;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public int getAmount() {
		return amount;
	}

	public String getCurrency() {
		return currency;
	}

	public String getPaymentMethod() {
		return paymentMethod;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public void setHttpStatus(int httpStatus) {
		this.httpStatus = httpStatus;
	}

	public void setBody(String body) {
		this.body = body;
	}

	public int getHttpStatus() {
		return httpStatus;
	}

	public String getBody() {
		return body;
	}

}
