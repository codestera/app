package com.fgc.app.catalog;

import java.util.Set;

import com.fgc.app.money.Money;

public final class Gadget extends Product implements Discountable, Shippable {

	private final int warrantyMonths;
	private final int weightGrams;

	public Gadget(String sku, String name, Money price, Category category, Set<String> tags, int warrantyMonths,
			int weightGrams) {
		super(sku, name, price, category, tags);
		if (warrantyMonths < 0) {
			throw new IllegalArgumentException("warranty cannot be negative");
		}
		if (weightGrams < 0) {
			throw new IllegalArgumentException("weight cannot be negative");
		}
		this.warrantyMonths = warrantyMonths;
		this.weightGrams = weightGrams;
	}

	public int warrantyMonths() {
		return warrantyMonths;
	}

	@Override
	public int weightGrams() {
		return weightGrams;
	}

	@Override
	public String productType() {
		return "gadget";
	}

	@Override
	public String details() {
		return warrantyMonths + "-month warranty, " + weightGrams + " g";
	}

}
