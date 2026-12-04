package com.fgc.app.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * USD amounts. Natural order is the numeric amount, which is what
 * {@link Comparable} is for. Name and price browsing use a separate
 * {@link java.util.Comparator} on products instead of changing this order.
 */
public final class Money implements Comparable<Money> {

	private final BigDecimal amount;
	private final String currency;

	private Money(BigDecimal amount, String currency) {
		this.amount = amount.setScale(2, RoundingMode.HALF_UP);
		this.currency = currency;
	}

	public static Money usd(String amount) {
		if (amount == null || amount.isBlank()) {
			throw new IllegalArgumentException("Amount is required");
		}
		return new Money(new BigDecimal(amount.trim()), "USD");
	}

	public static Money usd(BigDecimal amount) {
		if (amount == null) {
			throw new IllegalArgumentException("Amount is required");
		}
		return new Money(amount, "USD");
	}

	public static Money zeroUsd() {
		return usd("0.00");
	}

	public BigDecimal amount() {
		return amount;
	}

	public String currency() {
		return currency;
	}

	public Money plus(Money other) {
		requireSameCurrency(other);
		return new Money(amount.add(other.amount), currency);
	}

	public Money minus(Money other) {
		requireSameCurrency(other);
		return new Money(amount.subtract(other.amount), currency);
	}

	public Money times(int quantity) {
		return new Money(amount.multiply(BigDecimal.valueOf(quantity)), currency);
	}

	public Money percentOff(int percent) {
		if (percent < 0 || percent > 100) {
			throw new IllegalArgumentException("percent must be between 0 and 100");
		}
		BigDecimal multiplier = BigDecimal.valueOf(100 - percent).movePointLeft(2);
		return new Money(amount.multiply(multiplier), currency);
	}

	public int minorUnits() {
		return amount.movePointRight(2).intValueExact();
	}

	@Override
	public int compareTo(Money other) {
		requireSameCurrency(other);
		return amount.compareTo(other.amount);
	}

	@Override
	public boolean equals(Object obj) {
		return obj instanceof Money other && amount.equals(other.amount) && currency.equals(other.currency);
	}

	@Override
	public int hashCode() {
		return Objects.hash(amount, currency);
	}

	@Override
	public String toString() {
		return amount.toPlainString() + " " + currency;
	}

	private void requireSameCurrency(Money other) {
		if (!currency.equals(other.currency)) {
			throw new IllegalArgumentException("Currency mismatch: " + currency + " vs " + other.currency);
		}
	}

}
