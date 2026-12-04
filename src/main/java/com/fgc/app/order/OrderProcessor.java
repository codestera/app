package com.fgc.app.order;

import java.util.ArrayList;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;

import com.fgc.app.cart.Cart;
import com.fgc.app.catalog.Product;
import com.fgc.app.catalog.CatalogService;
import com.fgc.app.customer.CustomerDirectory;
import com.fgc.app.inventory.Inventory;
import com.fgc.app.money.Money;
import com.fgc.app.pricing.PriceEngine;

/**
 * Checkout template. Subclasses choose the speed and the fee. The steps stay
 * here so standard and express cannot drift apart: price the snapshot, then
 * in one transaction claim, reserve, save, and publish the order facts. The
 * card is already authorized by the payment service before this transaction.
 */
public abstract class OrderProcessor {
	private final CatalogService catalog;
	private final Inventory inventory;
	private final PriceEngine prices;
	private final OrderBook orders;
	private final FulfillmentBoard fulfillment;
	private final ReceiptOutbox outbox;
	private final ReceiptPrinter receipts;
	private final CustomerDirectory customers;
	private final ApplicationEventPublisher events;
	private final CheckoutClaims claims;

	protected OrderProcessor(CatalogService catalog, Inventory inventory, PriceEngine prices, OrderBook orders,
			FulfillmentBoard fulfillment, ReceiptOutbox outbox, ReceiptPrinter receipts, CustomerDirectory customers,
			ApplicationEventPublisher events, CheckoutClaims claims) {
		this.catalog = catalog;
		this.inventory = inventory;
		this.prices = prices;
		this.orders = orders;
		this.fulfillment = fulfillment;
		this.outbox = outbox;
		this.receipts = receipts;
		this.customers = customers;
		this.events = events;
		this.claims = claims;
	}

	/** Price a snapshot before the cart lock is taken. Catalog lookup stays outside that lock. */
	public final Prepared prepare(Cart cart) {
		List<Cart.CapturedLine> pricedFrom = cart.capture();
		if (pricedFrom.isEmpty()) {
			throw new IllegalArgumentException("Cart is empty");
		}
		return new Prepared(pricedFrom, price(pricedFrom));
	}

	public final Money total(List<Order.Line> lines) {
		Money merchandise = Money.zeroUsd();
		for (Order.Line line : lines) {
			merchandise = merchandise.plus(line.lineTotal());
		}
		return merchandise.plus(shippingFee());
	}

	public final Order placeOrder(String orderId, String email, String idempotencyKey, String cartId, List<Order.Line> lines,
			String token, ShipAddress destination, String chargeId) {
		Order order = new Order(orderId, email, speed(), shippingFee(), lines);
		order.assignDestination(destination);
		order.rememberToken(token);
		order.assignCharge(chargeId);
		claims.hold(email, idempotencyKey, cartId, speed().name(), order.id());
		inventory.reserve(order.lines());
		order.attachReceipt(receipts.print(order));
		orders.save(order);
		long sequence = order.placedAt().toEpochMilli();
		fulfillment.accept(order.id(), order.speed(), sequence);
		outbox.enqueue(order.id(), sequence);
		customers.remember(email);
		events.publishEvent(new PaymentAuthorized(order.id(), order.email(), order.phone(),
				"Order " + order.id() + " total " + order.total()));
		events.publishEvent(new OrderPlaced(order.id(), order.speed().name(), sequence));
		return order;
	}

	public record Prepared(List<Cart.CapturedLine> captured, List<Order.Line> lines) {
	}

	private List<Order.Line> price(List<Cart.CapturedLine> lines) {
		List<Order.Line> orderLines = new ArrayList<>();
		for (Cart.CapturedLine line : lines) {
			Product product = catalog.require(line.sku());
			Money sale = prices.salePrice(product, line.listPrice());
			orderLines.add(new Order.Line(line.sku(), line.name(), line.quantity(), line.listPrice(), sale));
		}
		return orderLines;
	}

	protected abstract ShippingSpeed speed();

	protected abstract Money shippingFee();

}
