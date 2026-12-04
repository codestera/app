package com.fgc.app.pricing;

import com.fgc.app.catalog.Book;
import com.fgc.app.catalog.Product;
import com.fgc.app.money.Money;

/** Standing policy: books at or above a minimum list price take a percent off. */
public final class BookPercentOff implements DiscountRule {

	private final int percent;
	private final Money minimum;

	public BookPercentOff(int percent, Money minimum) {
		this.percent = percent;
		this.minimum = minimum;
	}

	@Override
	public boolean appliesTo(Product product, Money listPrice) {
		return product instanceof Book && listPrice.compareTo(minimum) >= 0;
	}

	@Override
	public Money apply(Product product, Money listPrice) {
		return listPrice.percentOff(percent);
	}

	@Override
	public String label() {
		return percent + "% off books " + minimum + " and up";
	}

}
