package com.fgc.app.order.persistence;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "shop_order")
public class OrderEntity {

	@Id
	private String id;

	private String email;

	private String speed;

	private String status;

	@Column(name = "shipping_fee")
	private BigDecimal shippingFee;

	@Column(length = 3)
	private String currency;

	@JdbcTypeCode(SqlTypes.LONGVARCHAR)
	@Column(columnDefinition = "text")
	private String receipt;

	@Column(name = "receipt_sent")
	private boolean receiptSent;

	@Column(name = "placed_at")
	private Instant placedAt;

	@Column(name = "payment_id", length = 36)
	private String paymentId;

	@Column(name = "payment_status", length = 16)
	private String paymentStatus;

	@Column(length = 32)
	private String phone;

	@Column(name = "ship_name", length = 200)
	private String shipName;

	@Column(name = "ship_line1", length = 200)
	private String shipLine1;

	@Column(name = "ship_city", length = 100)
	private String shipCity;

	@Column(name = "ship_region", length = 100)
	private String shipRegion;

	@Column(name = "ship_postal", length = 20)
	private String shipPostal;

	@Column(name = "tracking_number", length = 32)
	private String trackingNumber;

	@Column(name = "payment_token", length = 200)
	private String paymentToken;

	protected OrderEntity() {
	}

	public OrderEntity(String id, String email, String speed, String status, BigDecimal shippingFee, String currency,
			String receipt, boolean receiptSent, Instant placedAt, String paymentId, String paymentStatus, String phone,
			String shipName, String shipLine1, String shipCity, String shipRegion, String shipPostal, String trackingNumber) {
		this.id = id;
		this.email = email;
		this.speed = speed;
		this.status = status;
		this.shippingFee = shippingFee;
		this.currency = currency;
		this.receipt = receipt;
		this.receiptSent = receiptSent;
		this.placedAt = placedAt;
		this.paymentId = paymentId;
		this.paymentStatus = paymentStatus;
		this.phone = phone;
		this.shipName = shipName;
		this.shipLine1 = shipLine1;
		this.shipCity = shipCity;
		this.shipRegion = shipRegion;
		this.shipPostal = shipPostal;
		this.trackingNumber = trackingNumber;
	}

	public String getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getSpeed() {
		return speed;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public BigDecimal getShippingFee() {
		return shippingFee;
	}

	public String getReceipt() {
		return receipt;
	}

	public void setReceipt(String receipt) {
		this.receipt = receipt;
	}

	public boolean isReceiptSent() {
		return receiptSent;
	}

	public void setReceiptSent(boolean receiptSent) {
		this.receiptSent = receiptSent;
	}

	public Instant getPlacedAt() {
		return placedAt;
	}

	public String getPaymentId() {
		return paymentId;
	}

	public void setPaymentId(String paymentId) {
		this.paymentId = paymentId;
	}

	public String getPaymentStatus() {
		return paymentStatus;
	}

	public void setPaymentStatus(String paymentStatus) {
		this.paymentStatus = paymentStatus;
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

	public String getTrackingNumber() {
		return trackingNumber;
	}

	public void setTrackingNumber(String trackingNumber) {
		this.trackingNumber = trackingNumber;
	}

	public String getPaymentToken() {
		return paymentToken;
	}

	public void setPaymentToken(String paymentToken) {
		this.paymentToken = paymentToken;
	}

}
