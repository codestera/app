package com.fgc.app.common;

public final class OutOfStockException extends ShopException {

	public OutOfStockException(String sku, int requested, int available) {
		super("Only " + available + " of " + sku + " left; requested " + requested);
	}

	/** Rebuilds the activity failure for the HTTP caller. The stock numbers are already in the message. */
	public OutOfStockException(String message) {
		super(message);
	}

}
