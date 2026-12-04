package com.fgc.app.catalog.web;

import java.util.List;

import com.fgc.app.catalog.Book;
import com.fgc.app.catalog.Gadget;
import com.fgc.app.catalog.GiftCard;
import com.fgc.app.catalog.Product;

public record ProductResponse(String sku, String type, String name, String category, String price, int stock,
		List<String> tags, String details, int weightGrams, boolean envelope, String author, String isbn,
		int warrantyMonths) {

	public static ProductResponse from(Product product, int stock) {
		String author = switch (product) {
			case Book book -> book.author();
			case Gadget ignored -> "";
			case GiftCard ignored -> "";
		};
		String isbn = switch (product) {
			case Book book -> book.isbn();
			case Gadget ignored -> "";
			case GiftCard ignored -> "";
		};
		int warranty = switch (product) {
			case Gadget gadget -> gadget.warrantyMonths();
			case Book ignored -> 0;
			case GiftCard ignored -> 0;
		};
		boolean envelope = switch (product) {
			case Book book -> book.lightEnoughForEnvelope();
			case Gadget gadget -> gadget.lightEnoughForEnvelope();
			case GiftCard card -> card.lightEnoughForEnvelope();
		};
		return new ProductResponse(product.id(), product.productType(), product.name(), product.category().name(),
				product.listPrice().toString(), stock, product.tags().stream().sorted().toList(), product.details(),
				product.weightGrams(), envelope, author, isbn, warranty);
	}

}
