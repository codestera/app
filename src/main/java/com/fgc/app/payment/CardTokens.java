package com.fgc.app.payment;

/**
 * A token stands in for the card. A primary account number is rejected here so
 * it is never stored.
 */
public final class CardTokens {

	private CardTokens() {
	}

	/** Shape only. A decline is decided by the payment service. */
	public static void requireShape(String token) {
		if (token == null || token.isBlank()) {
			throw new IllegalArgumentException("paymentToken is required");
		}
		String value = token.trim();
		boolean digits = value.length() >= 13 && value.length() <= 19 && value.chars().allMatch(Character::isDigit);
		if (digits) {
			throw new IllegalArgumentException("Send a payment token, not a card number");
		}
		if (!value.startsWith("tok_")) {
			throw new IllegalArgumentException("paymentToken must be a tok_ token");
		}
	}

}
