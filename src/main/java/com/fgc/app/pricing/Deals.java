package com.fgc.app.pricing;

import org.springframework.stereotype.Service;

import com.fgc.app.catalog.Book;
import com.fgc.app.catalog.BookShelf;
import com.fgc.app.catalog.CatalogService;
import com.fgc.app.catalog.Deal;
import com.fgc.app.catalog.Gadget;
import com.fgc.app.catalog.PricedCatalog;

@Service
public class Deals {

	private final CatalogService catalog;
	private final PriceEngine prices;

	public Deals(CatalogService catalog, PriceEngine prices) {
		this.catalog = catalog;
		this.prices = prices;
	}

	public Deal<Book> bestBook() {
		PricedCatalog<Book> shelf = new PricedCatalog<>();
		BookShelf books = catalog.books();
		for (Book book : books) {
			shelf.add(book);
		}
		return DealQueries.biggestSavings(shelf.items(), prices);
	}

	public Deal<Gadget> bestGadget() {
		PricedCatalog<Gadget> shelf = new PricedCatalog<>();
		catalog.gadgets().forEach(shelf::add);
		return DealQueries.biggestSavings(shelf.items(), prices);
	}

}
