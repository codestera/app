package com.fgc.app.catalog;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import com.fgc.app.common.Identifiable;
import com.fgc.app.money.Money;

/**
 * Sealed so the shop only sells books, gadgets, and gift cards. Natural order
 * is the sku ({@link Comparable}). Subclasses add {@link Discountable} and
 * {@link Shippable}. Those interfaces are not repeated on this class, so a
 * bound can say {@code T extends Product & Discountable & Shippable} without
 * inheriting {@code Comparable} twice.
 */
public abstract sealed class Product implements Identifiable<String>, Comparable<Product>
		permits Book, Gadget, GiftCard {

	private final String sku;
	private final String name;
	private final Money price;
	private final Category category;
	private final Set<String> tags;

	protected Product(String sku, String name, Money price, Category category, Set<String> tags) {
		if (sku == null || sku.isBlank()) {
			throw new IllegalArgumentException("sku is required");
		}
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("name is required");
		}
		if (price == null || price.compareTo(Money.zeroUsd()) <= 0) {
			throw new IllegalArgumentException("price must be positive");
		}
		if (category == null) {
			throw new IllegalArgumentException("category is required");
		}
		this.sku = sku.trim();
		this.name = name.trim();
		this.price = price;
		this.category = category;
		this.tags = copyTags(tags);
	}

	@Override
	public final String id() {
		return sku;
	}

	public final String name() {
		return name;
	}

	public final Money listPrice() {
		return price;
	}

	public final Category category() {
		return category;
	}

	public final Set<String> tags() {
		return tags;
	}

	public abstract String productType();

	public abstract String details();

	public abstract int weightGrams();

	@Override
	public final int compareTo(Product other) {
		return sku.compareTo(other.sku);
	}

	@Override
	public final boolean equals(Object obj) {
		return obj instanceof Product other && sku.equals(other.sku);
	}

	@Override
	public final int hashCode() {
		return Objects.hash(sku);
	}

	@Override
	public String toString() {
		return productType() + "[" + sku + " " + name + "]";
	}

	private static Set<String> copyTags(Set<String> tags) {
		if (tags == null || tags.isEmpty()) {
			throw new IllegalArgumentException("At least one tag is required");
		}
		Set<String> copy = new HashSet<>();
		for (String tag : tags) {
			if (tag == null || tag.isBlank()) {
				throw new IllegalArgumentException("Tags cannot be blank");
			}
			copy.add(tag.trim());
		}
		return Set.copyOf(copy);
	}

}
