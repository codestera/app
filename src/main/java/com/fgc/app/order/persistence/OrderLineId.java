package com.fgc.app.order.persistence;

import java.io.Serializable;
import java.util.Objects;

public class OrderLineId implements Serializable {

	private String orderId;

	private int lineNo;

	public OrderLineId() {
	}

	public OrderLineId(String orderId, int lineNo) {
		this.orderId = orderId;
		this.lineNo = lineNo;
	}

	@Override
	public boolean equals(Object obj) {
		return obj instanceof OrderLineId other && lineNo == other.lineNo && Objects.equals(orderId, other.orderId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(orderId, lineNo);
	}

}
