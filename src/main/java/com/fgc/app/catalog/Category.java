package com.fgc.app.catalog;

import java.util.Locale;

/** A shop department. Natural order is the name, which is what the category menu uses. */
public final class Category implements Comparable<Category> {

	public static final Category BOOKS = new Category("Books");
	public static final Category GADGETS = new Category("Gadgets");
	public static final Category GIFT_CARDS = new Category("Gift Cards");

	private final String name;

	public Category(String name) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("Category name is required");
		}
		this.name = name.trim();
	}

	public String name() {
		return name;
	}

	@Override
	public int compareTo(Category other) {
		return name.compareToIgnoreCase(other.name);
	}

	@Override
	public boolean equals(Object obj) {
		return obj instanceof Category other && name.equalsIgnoreCase(other.name);
	}

	@Override
	public int hashCode() {
		return name.toLowerCase(Locale.ROOT).hashCode();
	}

	@Override
	public String toString() {
		return name;
	}

}
