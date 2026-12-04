package com.fgc.app.catalog.persistence.jpa;

import java.math.BigDecimal;
import java.util.Set;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("book")
public class BookEntity extends ProductEntity {

	private String author;

	private String isbn;

	protected BookEntity() {
	}

	public BookEntity(String sku, String name, BigDecimal priceAmount, String currency, String category, int weightGrams,
			Set<String> tags, String author, String isbn) {
		super(sku, name, priceAmount, currency, category, weightGrams, tags);
		this.author = author;
		this.isbn = isbn;
	}

	public String getAuthor() {
		return author;
	}

	public String getIsbn() {
		return isbn;
	}

}
