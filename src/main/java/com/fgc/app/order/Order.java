package com.fgc.app.order;

import java.time.Instant;
import java.util.List;

import com.fgc.app.common.Identifiable;
import com.fgc.app.common.SkuQuantity;
import com.fgc.app.money.Money;

/**
 * A placed order. {@link Line} is a static nested class: it is a snapshot of
 * prices and does not need the enclosing order to exist.
 */
public final class Order implements Identifiable<String> {

	private final String id;
	private final String email;
	private final ShippingSpeed speed;
	private final Money shippingFee;
	private final Instant placedAt;
	private final List<Line> lines;
	private OrderStatus status;
	private String receipt;
	private boolean receiptSent;
	private String paymentId;
	private String paymentStatus;
	private String phone;
	private String shipName;
	private String shipLine1;
	private String shipCity;
	private String shipRegion;
	private String shipPostal;
	private String trackingNumber;
	private String paymentToken;

	public Order(String id, String email, ShippingSpeed speed, Money shippingFee, List<Line> lines) {
		this(id, email, speed, shippingFee, Instant.now(), OrderStatus.PLACED, "", false, lines, null, null, null, null,
				null, null, null, null, null, null);
	}

	public static Order restore(String id, String email, ShippingSpeed speed, Money shippingFee, Instant placedAt,
			OrderStatus status, String receipt, boolean receiptSent, List<Line> lines, String paymentId,
			String paymentStatus, String phone, String shipName, String shipLine1, String shipCity, String shipRegion,
			String shipPostal, String trackingNumber, String paymentToken) {
		return new Order(id, email, speed, shippingFee, placedAt, status, receipt, receiptSent, lines, paymentId,
				paymentStatus, phone, shipName, shipLine1, shipCity, shipRegion, shipPostal, trackingNumber, paymentToken);
	}

	private Order(String id, String email, ShippingSpeed speed, Money shippingFee, Instant placedAt, OrderStatus status,
			String receipt, boolean receiptSent, List<Line> lines, String paymentId, String paymentStatus, String phone,
			String shipName, String shipLine1, String shipCity, String shipRegion, String shipPostal, String trackingNumber,
			String paymentToken) {
		this.id = id;
		this.email = email;
		this.speed = speed;
		this.shippingFee = shippingFee;
		this.placedAt = placedAt;
		this.status = status;
		this.receipt = receipt;
		this.receiptSent = receiptSent;
		this.lines = List.copyOf(lines);
		this.paymentId = paymentId;
		this.paymentStatus = paymentStatus;
		this.phone = phone;
		this.shipName = shipName;
		this.shipLine1 = shipLine1;
		this.shipCity = shipCity;
		this.shipRegion = shipRegion;
		this.shipPostal = shipPostal;
		this.trackingNumber = trackingNumber;
		this.paymentToken = paymentToken;
	}

	public void rememberToken(String paymentToken) {
		this.paymentToken = paymentToken;
	}

	public String paymentToken() {
		return paymentToken;
	}

	@Override
	public String id() {
		return id;
	}

	public String email() {
		return email;
	}

	public ShippingSpeed speed() {
		return speed;
	}

	public Money shippingFee() {
		return shippingFee;
	}

	public Instant placedAt() {
		return placedAt;
	}

	public List<Line> lines() {
		return lines;
	}

	public OrderStatus status() {
		return status;
	}

	public String receipt() {
		return receipt;
	}

	public boolean receiptSent() {
		return receiptSent;
	}

	public Money merchandiseTotal() {
		return lines.stream().map(Line::lineTotal).reduce(Money.zeroUsd(), Money::plus);
	}

	public Money total() {
		return merchandiseTotal().plus(shippingFee);
	}

	public void attachReceipt(String receipt) {
		this.receipt = receipt;
	}

	public void markShipped() {
		this.status = OrderStatus.SHIPPED;
	}

	public void markReceiptSent() {
		this.receiptSent = true;
	}

	public void assignCharge(String paymentId) {
		this.paymentId = paymentId;
		this.paymentStatus = "AUTHORIZED";
	}

	public void assignDestination(ShipAddress address) {
		this.phone = address.phone();
		this.shipName = address.name();
		this.shipLine1 = address.line1();
		this.shipCity = address.city();
		this.shipRegion = address.region();
		this.shipPostal = address.postalCode();
	}

	public void markCaptured() {
		this.paymentStatus = "CAPTURED";
	}

	public void assignTracking(String trackingNumber) {
		this.trackingNumber = trackingNumber;
	}

	public String paymentId() {
		return paymentId;
	}

	public String paymentStatus() {
		return paymentStatus;
	}

	public String phone() {
		return phone;
	}

	public String shipName() {
		return shipName;
	}

	public String shipLine1() {
		return shipLine1;
	}

	public String shipCity() {
		return shipCity;
	}

	public String shipRegion() {
		return shipRegion;
	}

	public String shipPostal() {
		return shipPostal;
	}

	public String trackingNumber() {
		return trackingNumber;
	}

	/** Prices captured at checkout. Static because the line outlives the pricing step. */
	public static final class Line implements SkuQuantity {

		private final String sku;
		private final String name;
		private final int quantity;
		private final Money listPrice;
		private final Money salePrice;

		public Line(String sku, String name, int quantity, Money listPrice, Money salePrice) {
			this.sku = sku;
			this.name = name;
			this.quantity = quantity;
			this.listPrice = listPrice;
			this.salePrice = salePrice;
		}

		@Override
		public String sku() {
			return sku;
		}

		public String name() {
			return name;
		}

		@Override
		public int quantity() {
			return quantity;
		}

		public Money listPrice() {
			return listPrice;
		}

		public Money salePrice() {
			return salePrice;
		}

		public Money lineTotal() {
			return salePrice.times(quantity);
		}

	}

}
