package com.fgc.app.common;

/** The same idempotency key was sent again for a different checkout. */
public class IdempotencyException extends RuntimeException {

	public IdempotencyException(String message) {
		super(message);
	}

}
