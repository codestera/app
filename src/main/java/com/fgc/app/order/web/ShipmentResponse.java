package com.fgc.app.order.web;

import com.fgc.app.order.Order;

public record ShipmentResponse(String orderId, String status, String speed, String paymentStatus, String trackingNumber) {

	public static ShipmentResponse from(Order order) {
		return new ShipmentResponse(order.id(), order.status().name(), order.speed().name(), order.paymentStatus(),
				order.trackingNumber());
	}

}
