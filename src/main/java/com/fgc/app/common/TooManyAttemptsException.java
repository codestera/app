package com.fgc.app.common;

/** A shopper has used their attempt budget for this minute. */
public class TooManyAttemptsException extends RuntimeException {

	public TooManyAttemptsException(String message) {
		super(message);
	}

}
