package com.fgc.app.order.web;

import java.util.List;

import com.fgc.app.order.Order;

public record OrderResponse(String id, String email, String speed, String status, String paymentStatus,
		String merchandiseTotal, String shippingFee, String total, boolean receiptSent, String receipt,
		String trackingNumber, List<OrderLineResponse> lines) {

	/** Checkout waited for authorization. Capture may already have finished. */
	public OrderResponse asAuthorized() {
		if (!"CAPTURED".equals(paymentStatus)) {
			return this;
		}
		return new OrderResponse(id, email, speed, status, "AUTHORIZED", merchandiseTotal, shippingFee, total,
				receiptSent, receipt, trackingNumber, lines);
	}

	public static OrderResponse from(Order order) {
		List<OrderLineResponse> lines = order.lines().stream()
				.map(line -> new OrderLineResponse(line.sku(), line.name(), line.quantity(), line.listPrice().toString(),
						line.salePrice().toString(), line.lineTotal().toString()))
				.toList();
		return new OrderResponse(order.id(), order.email(), order.speed().name(), order.status().name(),
				order.paymentStatus(), order.merchandiseTotal().toString(), order.shippingFee().toString(),
				order.total().toString(), order.receiptSent(), order.receipt(), order.trackingNumber(), lines);
	}

	public record OrderLineResponse(String sku, String name, int quantity, String listPrice, String salePrice,
			String lineTotal) {
	}

}
