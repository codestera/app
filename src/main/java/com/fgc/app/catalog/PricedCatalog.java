package com.fgc.app.catalog;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.TreeSet;

/**
 * Discount shelf. The bound is one class plus two interfaces. Gift cards are
 * shippable but not discountable, so they cannot be added. Sku order comes from
 * {@link Product#compareTo}, which is already {@code Comparable<Product>}. Java
 * rejects a second {@code Comparable} bound with a different type argument.
 */
public final class PricedCatalog<T extends Product & Discountable & Shippable> implements Iterable<T> {

	private final TreeSet<T> items = new TreeSet<>();

	public void add(T item) {
		items.add(item);
	}

	public int size() {
		return items.size();
	}

	public Collection<T> items() {
		return List.copyOf(items);
	}

	@Override
	public Iterator<T> iterator() {
		return Collections.unmodifiableCollection(items).iterator();
	}

}
