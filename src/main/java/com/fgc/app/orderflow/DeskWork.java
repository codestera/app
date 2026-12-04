package com.fgc.app.orderflow;

import org.springframework.stereotype.Service;

import com.fgc.app.order.Order;
import com.fgc.app.order.Warehouse;

/** Activity worker. Ship runs after the payment service has captured. */
@Service
public class DeskWork implements OrderActivities {

	private final Warehouse warehouse;

	public DeskWork(Warehouse warehouse) {
		this.warehouse = warehouse;
	}

	@Override
	public void ship(String orderId) {
		Order order = warehouse.ship(orderId);
		if (!"CAPTURED".equals(order.paymentStatus())) {
			throw new IllegalStateException("Charge was not captured");
		}
	}

}
