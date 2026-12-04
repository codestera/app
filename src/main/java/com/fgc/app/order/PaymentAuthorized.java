package com.fgc.app.order;

import org.springframework.modulith.events.Externalized;

/**
 * The fulfillment workflow authorized the card. The row is written in that
 * same transaction. Kafka receives it after the commit.
 */
@Externalized("order.PaymentAuthorized::#{#this.orderId()}")
public record PaymentAuthorized(String orderId, String email, String phone, String body) {
}
