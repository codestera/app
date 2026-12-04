package com.fgc.app.catalog;

import java.util.Set;

import com.fgc.app.money.Money;

/** A product that ships and has a list price, and is deliberately not {@link Discountable}. */
public final class GiftCard extends Product implements Shippable {

	private final int weightGrams;

	public GiftCard(String sku, String name, Money price, Category category, Set<String> tags, int weightGrams) {
		super(sku, name, price, category, tags);
		if (weightGrams < 0) {
			throw new IllegalArgumentException("weight cannot be negative");
		}
		this.weightGrams = weightGrams;
	}

	@Override
	public int weightGrams() {
		return weightGrams;
	}

	@Override
	public String productType() {
		return "gift-card";
	}

	@Override
	public String details() {
		return "Not discountable. " + weightGrams + " g";
	}

}
