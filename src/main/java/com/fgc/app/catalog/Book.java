package com.fgc.app.catalog;

import java.util.Set;

import com.fgc.app.money.Money;

public final class Book extends Product implements Discountable, Shippable {

	private final String author;
	private final String isbn;
	private final int weightGrams;

	public Book(String sku, String name, Money price, Category category, Set<String> tags, String author, String isbn,
			int weightGrams) {
		super(sku, name, price, category, tags);
		if (author == null || author.isBlank()) {
			throw new IllegalArgumentException("author is required");
		}
		if (isbn == null || isbn.isBlank()) {
			throw new IllegalArgumentException("isbn is required");
		}
		if (weightGrams < 0) {
			throw new IllegalArgumentException("weight cannot be negative");
		}
		this.author = author.trim();
		this.isbn = isbn.trim();
		this.weightGrams = weightGrams;
	}

	public String author() {
		return author;
	}

	public String isbn() {
		return isbn;
	}

	@Override
	public int weightGrams() {
		return weightGrams;
	}

	@Override
	public String productType() {
		return "book";
	}

	@Override
	public String details() {
		return "by " + author + ", ISBN " + isbn + ", " + weightGrams + " g";
	}

}
