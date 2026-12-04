package com.fgc.app.order;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fgc.app.order.persistence.OutboxEntity;

@Service
public class MailRoom {

	private final ReceiptOutbox outbox;
	private final OrderBook orders;

	public MailRoom(ReceiptOutbox outbox, OrderBook orders) {
		this.outbox = outbox;
		this.orders = orders;
	}

	@Transactional
	public Optional<SentMail> sendNext() {
		return outbox.nextId().map(this::send);
	}

	@Transactional
	public SentMail send(String orderId) {
		Order order = record(orderId);
		boolean sms = order.phone() != null && !order.phone().isBlank();
		return new SentMail(order, true, sms);
	}

	/** The notification consumer calls this after ORDER_CONFIRMED is stored. */
	@Transactional
	public void recordSent(String orderId) {
		record(orderId);
	}

	private Order record(String orderId) {
		Order order = orders.lock(orderId);
		OutboxEntity row = outbox.lock(orderId);
		if (row.isSent()) {
			return order;
		}
		order.markReceiptSent();
		orders.save(order);
		row.setSent(true);
		row.setSentAt(Instant.now());
		return order;
	}

	public record SentMail(Order order, boolean email, boolean sms) {
	}

}
