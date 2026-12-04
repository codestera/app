package com.fgc.app.common;

/** The acquirer refused the token. Reserved stock for that order is released. */
public class PaymentDeclinedException extends RuntimeException {

	public PaymentDeclinedException(String message) {
		super(message);
	}

}
