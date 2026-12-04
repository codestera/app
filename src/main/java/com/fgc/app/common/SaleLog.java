package com.fgc.app.common;

import org.slf4j.MDC;

/** Puts the order id and the charge id on the log line. Never a PAN or a raw token. */
public final class SaleLog {

	public static final String ORDER_ID = "orderId";
	public static final String CHARGE_ID = "chargeId";

	private SaleLog() {
	}

	public static void order(String orderId) {
		if (orderId != null && !orderId.isBlank()) {
			MDC.put(ORDER_ID, orderId);
		}
	}

	public static void charge(String chargeId) {
		if (chargeId != null && !chargeId.isBlank()) {
			MDC.put(CHARGE_ID, chargeId);
		}
	}

	public static void clear() {
		MDC.remove(ORDER_ID);
		MDC.remove(CHARGE_ID);
	}

}
