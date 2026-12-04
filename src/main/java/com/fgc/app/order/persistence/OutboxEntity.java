package com.fgc.app.order.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "receipt_outbox")
public class OutboxEntity {

	@Id
	@Column(name = "order_id")
	private String orderId;

	@Column(name = "sequence_no")
	private long sequenceNo;

	private boolean sent;

	@Column(name = "sent_at")
	private Instant sentAt;

	protected OutboxEntity() {
	}

	public OutboxEntity(String orderId, long sequenceNo) {
		this.orderId = orderId;
		this.sequenceNo = sequenceNo;
		this.sent = false;
	}

	public String getOrderId() {
		return orderId;
	}

	public long getSequenceNo() {
		return sequenceNo;
	}

	public boolean isSent() {
		return sent;
	}

	public void setSent(boolean sent) {
		this.sent = sent;
	}

	public Instant getSentAt() {
		return sentAt;
	}

	public void setSentAt(Instant sentAt) {
		this.sentAt = sentAt;
	}

}
