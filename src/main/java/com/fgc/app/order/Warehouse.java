package com.fgc.app.order;

import java.time.Instant;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.fgc.app.common.SaleLog;
import com.fgc.app.order.persistence.FulfillmentJobEntity;
import com.fgc.app.payment.CardCharges;
import com.fgc.app.payment.Charge;
import com.fgc.app.shipping.Carrier;
import com.fgc.app.shipping.Destination;

@Service
public class Warehouse {

	private final FulfillmentBoard board;
	private final OrderBook orders;
	private final CardCharges charges;
	private final Carrier carrier;
	private final ApplicationEventPublisher events;
	private final TransactionTemplate transactions;

	public Warehouse(FulfillmentBoard board, OrderBook orders, CardCharges charges, Carrier carrier,
			ApplicationEventPublisher events, PlatformTransactionManager transactions) {
		this.board = board;
		this.orders = orders;
		this.charges = charges;
		this.carrier = carrier;
		this.events = events;
		this.transactions = new TransactionTemplate(transactions);
	}

	public Optional<Order> shipNext() {
		return board.nextId().map(this::ship);
	}

	public Order ship(String orderId) {
		SaleLog.order(orderId);
		try {
			Order order = orders.findById(orderId)
					.orElseThrow(() -> new IllegalStateException("Queued order " + orderId + " is missing"));
			if (order.paymentId() == null) {
				throw new IllegalStateException("Order " + orderId + " is not authorized");
			}
			SaleLog.charge(order.paymentId());
			Charge captured = charges.capture(order.paymentId());
			return transactions.execute(status -> apply(orderId, captured.status()));
		}
		finally {
			SaleLog.clear();
		}
	}

	private Order apply(String orderId, String chargeStatus) {
		FulfillmentJobEntity job = board.lock(orderId);
		Order order = orders.lock(orderId);
		if (job.isShipped()) {
			return order;
		}
		if ("canceled".equals(chargeStatus)) {
			job.setBlocked(true);
			return order;
		}
		if (!"succeeded".equals(chargeStatus)) {
			throw new IllegalStateException("Charge " + order.paymentId() + " cannot be captured");
		}
		String tracking = carrier.label(order.id(), order.speed().name(),
				new Destination(order.shipName(), order.shipLine1(), order.shipCity(), order.shipRegion(), order.shipPostal()));
		order.markCaptured();
		order.assignTracking(tracking);
		order.markShipped();
		orders.save(order);
		job.setShipped(true);
		job.setShippedAt(Instant.now());
		events.publishEvent(new OrderShipped(order.id(), order.email(), order.phone(),
				"Shipped " + order.speed().name() + " " + tracking));
		return order;
	}

}
