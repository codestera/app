package com.fgc.app.catalog;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;

/**
 * A shelf of one product type, loaded for one request. {@code Catalog<Book>}
 * is not a subtype of {@code Catalog<Product>}. Readers take
 * {@code Catalog<? extends Product>}.
 */
public class Catalog<T extends Product> implements CatalogView<T> {

	private final List<T> items;

	public Catalog(Collection<T> items) {
		this.items = List.copyOf(items);
	}

	public List<T> items() {
		return items;
	}

	@Override
	public int size() {
		return items.size();
	}

	@Override
	public Iterator<T> iterator() {
		return items.iterator();
	}

}
