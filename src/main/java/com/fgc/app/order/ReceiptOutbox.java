package com.fgc.app.order;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fgc.app.order.persistence.OutboxEntity;
import com.fgc.app.order.persistence.OutboxRepository;

@Service
public class ReceiptOutbox {

	private final OutboxRepository outbox;

	public ReceiptOutbox(OutboxRepository outbox) {
		this.outbox = outbox;
	}

	public void enqueue(String orderId, long sequence) {
		outbox.save(new OutboxEntity(orderId, sequence));
	}

	/** The oldest unsent confirmation. Does not mark it sent. */
	@Transactional
	public Optional<String> nextId() {
		return MailOrder.next(outbox.lockUnsent().stream().map(OutboxEntity::getOrderId).toList());
	}

	/** A declined order must not stay in the unsent count. */
	public void dismiss(String orderId) {
		OutboxEntity row = lock(orderId);
		if (!row.isSent()) {
			row.setSent(true);
			row.setSentAt(Instant.now());
		}
	}

	public OutboxEntity lock(String orderId) {
		return outbox.lockById(orderId)
				.orElseThrow(() -> new IllegalStateException("Receipt outbox row " + orderId + " is missing"));
	}

	public int waiting() {
		return Math.toIntExact(outbox.countBySentFalse());
	}

}
