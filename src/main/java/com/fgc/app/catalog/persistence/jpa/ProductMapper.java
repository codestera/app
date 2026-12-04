package com.fgc.app.catalog.persistence.jpa;

import java.util.Set;

import com.fgc.app.catalog.Book;
import com.fgc.app.catalog.Category;
import com.fgc.app.catalog.Gadget;
import com.fgc.app.catalog.GiftCard;
import com.fgc.app.catalog.Product;
import com.fgc.app.money.Money;

public final class ProductMapper {

	private ProductMapper() {
	}

	public static Product toShop(ProductEntity entity) {
		Money price = Money.usd(entity.getPriceAmount());
		Category category = new Category(entity.getCategory());
		Set<String> tags = Set.copyOf(entity.getTags());
		return switch (entity) {
			case BookEntity book -> new Book(book.getSku(), book.getName(), price, category, tags, book.getAuthor(),
					book.getIsbn(), book.getWeightGrams());
			case GadgetEntity gadget -> new Gadget(gadget.getSku(), gadget.getName(), price, category, tags,
					gadget.getWarrantyMonths(), gadget.getWeightGrams());
			case GiftCardEntity card -> new GiftCard(card.getSku(), card.getName(), price, category, tags,
					card.getWeightGrams());
			default -> throw new IllegalStateException("Unknown product row " + entity.getSku());
		};
	}

	public static ProductEntity toEntity(Product product) {
		return switch (product) {
			case Book book -> new BookEntity(book.id(), book.name(), book.listPrice().amount(), book.listPrice().currency(),
					book.category().name(), book.weightGrams(), Set.copyOf(book.tags()), book.author(), book.isbn());
			case Gadget gadget -> new GadgetEntity(gadget.id(), gadget.name(), gadget.listPrice().amount(),
					gadget.listPrice().currency(), gadget.category().name(), gadget.weightGrams(), Set.copyOf(gadget.tags()),
					gadget.warrantyMonths());
			case GiftCard card -> new GiftCardEntity(card.id(), card.name(), card.listPrice().amount(),
					card.listPrice().currency(), card.category().name(), card.weightGrams(), Set.copyOf(card.tags()));
		};
	}

}
