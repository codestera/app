package com.fgc.app.order;

import org.springframework.modulith.events.Externalized;

/**
 * The fulfillment workflow shipped the order and captured the card. The row
 * is written in that same transaction. Kafka receives it after the commit.
 */
@Externalized("order.OrderShipped::#{#this.orderId()}")
public record OrderShipped(String orderId, String email, String phone, String body) {
}
