package com.fgc.app.pricing;

import java.util.Collection;
import java.util.Comparator;

import com.fgc.app.catalog.Deal;
import com.fgc.app.catalog.Discountable;
import com.fgc.app.catalog.Product;
import com.fgc.app.catalog.Shippable;
import com.fgc.app.money.Money;

/**
 * Ranks discountable products. The bound lives here, next to the price engine,
 * so the catalog does not depend on pricing.
 */
public final class DealQueries {

	private DealQueries() {
	}

	/** Class bound plus two interface bounds. Gift cards are not discountable, so they cannot be passed. */
	public static <T extends Product & Discountable & Shippable> Deal<T> biggestSavings(Collection<T> products,
			PriceEngine prices) {
		T winner = products.stream()
				.max(Comparator.comparing((T product) -> savings(product, prices)).thenComparing(Product::id))
				.orElseThrow(() -> new IllegalArgumentException("No discountable products"));
		Money sale = prices.salePrice(winner, winner.listPrice());
		String label = prices.discountLabel(winner, winner.listPrice()).orElse("none");
		return new Deal<>(winner, winner.listPrice(), sale, winner.listPrice().minus(sale), label);
	}

	private static <T extends Product & Discountable & Shippable> Money savings(T product, PriceEngine prices) {
		return product.listPrice().minus(prices.salePrice(product, product.listPrice()));
	}

}
