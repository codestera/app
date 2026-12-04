package com.fgc.app.order;

import org.springframework.modulith.events.Externalized;

/**
 * Fact that an order committed. The registry row is written in that same
 * database transaction. Kafka receives it after the commit, on topic
 * {@code order.OrderPlaced}, keyed by the order id. The fulfillment consumer
 * starts one workflow from this fact.
 */
@Externalized("order.OrderPlaced::#{#this.orderId()}")
public record OrderPlaced(String orderId, String speed, long sequence) {
}
