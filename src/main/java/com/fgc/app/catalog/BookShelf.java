package com.fgc.app.catalog;

import java.util.Collection;
import java.util.List;

/** The book shelf. Author lookup filters this shelf. */
public class BookShelf extends Catalog<Book> {

	public BookShelf(Collection<Book> books) {
		super(books);
	}

	public List<Book> byAuthor(String author) {
		if (author == null || author.isBlank()) {
			throw new IllegalArgumentException("author is required");
		}
		String expected = author.trim();
		return items().stream().filter(book -> book.author().equalsIgnoreCase(expected)).toList();
	}

}
