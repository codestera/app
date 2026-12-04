package com.fgc.app.notification;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fgc.app.common.SaleLog;
import com.fgc.app.order.MailRoom;
import com.fgc.app.order.OrderShipped;
import com.fgc.app.order.PaymentAuthorized;

/**
 * Reads the payment and shipment facts and sends the shopper email and SMS.
 * The primary key on a notice ignores a redelivery.
 */
@Component
public class NoticeListener {

	private final Notices notices;
	private final MailRoom receipts;

	public NoticeListener(Notices notices, MailRoom receipts) {
		this.notices = notices;
		this.receipts = receipts;
	}

	@KafkaListener(topics = "order.PaymentAuthorized", groupId = "corner-notification")
	public void onAuthorized(PaymentAuthorized authorized) {
		SaleLog.order(authorized.orderId());
		try {
			notices.send(authorized.orderId(), "ORDER_CONFIRMED", authorized.email(), authorized.phone(), authorized.body());
			receipts.recordSent(authorized.orderId());
		}
		finally {
			SaleLog.clear();
		}
	}

	@KafkaListener(topics = "order.OrderShipped", groupId = "corner-notification")
	public void onShipped(OrderShipped shipped) {
		SaleLog.order(shipped.orderId());
		try {
			notices.send(shipped.orderId(), "SHIPPED", shipped.email(), shipped.phone(), shipped.body());
		}
		finally {
			SaleLog.clear();
		}
	}

}
