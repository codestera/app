package com.fgc.app.catalog;

import java.util.Comparator;

/**
 * Sorts that are not the product's natural sku order. {@link Product#compareTo}
 * stays sku-only; name and price are comparators so a caller can choose.
 */
public final class ProductComparators {

	public static final Comparator<Product> BY_NAME = Comparator.comparing(Product::name,
			String.CASE_INSENSITIVE_ORDER);

	public static final Comparator<Product> BY_PRICE = Comparator.comparing(Product::listPrice)
			.thenComparing(BY_NAME);

	private ProductComparators() {
	}

}
