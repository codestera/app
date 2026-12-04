package com.fgc.app.catalog;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.fgc.app.common.Identifiable;
import com.fgc.app.money.Money;

/**
 * Generic methods used by browsing and deals. Bounds and wildcards are here
 * because merging shelves and ranking discounts need them.
 */
public final class CatalogQueries {

	private CatalogQueries() {
	}

	/** Consumer wildcard: a list of books can be poured into a list of products. */
	public static <T> void copyInto(Iterable<T> source, Collection<? super T> destination) {
		for (T item : source) {
			destination.add(item);
		}
	}

	/** Producer and consumer wildcards together: read any identifiable, write its id. */
	public static void collectIds(Iterable<? extends Identifiable<String>> source, Collection<? super String> ids) {
		for (Identifiable<String> item : source) {
			ids.add(item.id());
		}
	}

	/** Producer wildcard: any product collection can be totaled, and nothing is added to it. */
	public static Money listValue(Collection<? extends Product> products) {
		Money total = Money.zeroUsd();
		for (Product product : products) {
			total = total.plus(product.listPrice());
		}
		return total;
	}

	/** Unbounded wildcard: the element type does not matter when only the size is needed. */
	public static int count(Collection<?> items) {
		return items.size();
	}

	/**
	 * {@code ? extends Product} is the readable form of a shelf. A
	 * {@code Catalog<Book>} fits here. It would not fit a {@code Catalog<Product>}
	 * parameter.
	 */
	public static List<String> names(Catalog<? extends Product> catalog) {
		if (catalog.empty()) {
			return List.of();
		}
		List<String> names = new ArrayList<>();
		for (Product product : catalog) {
			names.add(product.name());
		}
		names.sort(String.CASE_INSENSITIVE_ORDER);
		return List.copyOf(names);
	}

	/** Single bound: any product type, used for the gift-card shelf and price filters. */
	public static <T extends Product> List<T> pricedUnder(Collection<T> products, Money maxInclusive) {
		List<T> matches = new ArrayList<>();
		for (T product : products) {
			if (product.listPrice().compareTo(maxInclusive) <= 0) {
				matches.add(product);
			}
		}
		return List.copyOf(matches);
	}

	public static <T extends Product> List<T> sortedByName(Collection<T> products) {
		return products.stream().sorted(ProductComparators.BY_NAME).toList();
	}

	/**
	 * Single bound on {@link Comparable}. Used for categories, whose class does
	 * not already appear in the bound (that would inherit Comparable twice).
	 */
	public static <T extends Comparable<? super T>> List<T> sortedNaturally(Collection<T> items) {
		List<T> copy = new ArrayList<>(items);
		Collections.sort(copy);
		return List.copyOf(copy);
	}

	/** Class bound plus two interface bounds. Gift cards are not discountable, so they cannot be passed. */
	public static <T extends Product & Discountable & Shippable> List<T> sortedBySku(Collection<T> products) {
		List<T> copy = new ArrayList<>(products);
		copy.sort(Product::compareTo);
		return List.copyOf(copy);
	}

}
