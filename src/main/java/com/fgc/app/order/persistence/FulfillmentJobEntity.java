package com.fgc.app.order.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "fulfillment_job")
public class FulfillmentJobEntity {

	@Id
	@Column(name = "order_id")
	private String orderId;

	@Column(name = "dock_rank")
	private int dockRank;

	@Column(name = "sequence_no")
	private long sequenceNo;

	private boolean shipped;

	private boolean blocked;

	@Column(name = "shipped_at")
	private Instant shippedAt;

	protected FulfillmentJobEntity() {
	}

	public FulfillmentJobEntity(String orderId, int dockRank, long sequenceNo) {
		this.orderId = orderId;
		this.dockRank = dockRank;
		this.sequenceNo = sequenceNo;
		this.shipped = false;
		this.blocked = false;
	}

	public String getOrderId() {
		return orderId;
	}

	public int getDockRank() {
		return dockRank;
	}

	public long getSequenceNo() {
		return sequenceNo;
	}

	public boolean isShipped() {
		return shipped;
	}

	public void setShipped(boolean shipped) {
		this.shipped = shipped;
	}

	public Instant getShippedAt() {
		return shippedAt;
	}

	public void setShippedAt(Instant shippedAt) {
		this.shippedAt = shippedAt;
	}

	public boolean isBlocked() {
		return blocked;
	}

	public void setBlocked(boolean blocked) {
		this.blocked = blocked;
	}

}
