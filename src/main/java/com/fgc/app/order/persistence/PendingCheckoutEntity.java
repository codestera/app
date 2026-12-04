package com.fgc.app.order.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "checkout_pending")
public class PendingCheckoutEntity {

	@Id
	@Column(name = "charge_id", length = 64)
	private String chargeId;

	private String email;

	@Column(name = "idempotency_key", length = 200)
	private String idempotencyKey;

	@Column(name = "cart_id", length = 64)
	private String cartId;

	@Column(length = 16)
	private String speed;

	@Column(name = "payment_token", length = 200)
	private String paymentToken;

	private String phone;

	@Column(name = "ship_name")
	private String shipName;

	@Column(name = "ship_line1")
	private String shipLine1;

	@Column(name = "ship_city")
	private String shipCity;

	@Column(name = "ship_region")
	private String shipRegion;

	@Column(name = "ship_postal")
	private String shipPostal;

	@Column(name = "lines_json")
	private String linesJson;

	protected PendingCheckoutEntity() {
	}

	public PendingCheckoutEntity(String chargeId, String email, String idempotencyKey, String cartId, String speed,
			String paymentToken, String phone, String shipName, String shipLine1, String shipCity, String shipRegion,
			String shipPostal, String linesJson) {
		this.chargeId = chargeId;
		this.email = email;
		this.idempotencyKey = idempotencyKey;
		this.cartId = cartId;
		this.speed = speed;
		this.paymentToken = paymentToken;
		this.phone = phone;
		this.shipName = shipName;
		this.shipLine1 = shipLine1;
		this.shipCity = shipCity;
		this.shipRegion = shipRegion;
		this.shipPostal = shipPostal;
		this.linesJson = linesJson;
	}

	public String getChargeId() {
		return chargeId;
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

	public String getPaymentToken() {
		return paymentToken;
	}

	public String getPhone() {
		return phone;
	}

	public String getShipName() {
		return shipName;
	}

	public String getShipLine1() {
		return shipLine1;
	}

	public String getShipCity() {
		return shipCity;
	}

	public String getShipRegion() {
		return shipRegion;
	}

	public String getShipPostal() {
		return shipPostal;
	}

	public String getLinesJson() {
		return linesJson;
	}

}
