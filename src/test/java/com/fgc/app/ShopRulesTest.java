package com.fgc.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.fgc.app.cart.Cart;
import com.fgc.app.catalog.Book;
import com.fgc.app.catalog.BookShelf;
import com.fgc.app.catalog.Catalog;
import com.fgc.app.catalog.CatalogQueries;
import com.fgc.app.catalog.Category;
import com.fgc.app.catalog.Discountable;
import com.fgc.app.catalog.Gadget;
import com.fgc.app.catalog.GiftCard;
import com.fgc.app.catalog.PricedCatalog;
import com.fgc.app.catalog.Product;
import com.fgc.app.money.Money;
import com.fgc.app.payment.CardTokens;
import com.fgc.app.order.DockOrder;
import com.fgc.app.order.MailOrder;
import com.fgc.app.order.ShippingSpeed;
import com.fgc.app.pricing.DealQueries;
import com.fgc.app.pricing.PriceEngine;

class ShopRulesTest {

	private final PriceEngine prices = new PriceEngine();

	@Test
	void discountsFollowTheShelfRules() {
		Book expensive = book("book-generics", "Java Generics in Practice", "42.00");
		Book cheap = book("book-structures", "Data Structures Pocket Guide", "18.00");
		Gadget keypad = gadget("gadget-keypad", "Mechanical Keypad", "79.00");
		Gadget lamp = gadget("gadget-lamp", "USB-C Desk Lamp", "24.00");
		GiftCard card = card();

		assertEquals(Money.usd("37.80"), prices.salePrice(expensive, expensive.listPrice()));
		assertEquals(Money.usd("18.00"), prices.salePrice(cheap, cheap.listPrice()));
		assertEquals(Money.usd("74.00"), prices.salePrice(keypad, keypad.listPrice()));
		assertEquals(Money.usd("24.00"), prices.salePrice(lamp, lamp.listPrice()));
		assertEquals(Money.usd("25.00"), prices.salePrice(card, card.listPrice()));
		assertTrue(prices.discountLabel(card, card.listPrice()).isEmpty());
		Product asProduct = card;
		assertFalse(Discountable.class.isInstance(asProduct));
		assertTrue(card.lightEnoughForEnvelope());
		assertFalse(expensive.lightEnoughForEnvelope());
	}

	@Test
	void biggestSavingsPicksTheGenericsBook() {
		List<Book> books = List.of(book("book-generics", "Java Generics in Practice", "42.00"),
				book("book-spring", "Spring Boot Field Notes", "35.00"),
				book("book-structures", "Data Structures Pocket Guide", "18.00"));
		assertEquals("book-generics", DealQueries.biggestSavings(books, prices).product().id());
		assertEquals(Money.usd("4.20"), DealQueries.biggestSavings(books, prices).savings());
	}

	@Test
	void shelvesCanBeReadTogetherButStayTyped() {
		Book generics = book("book-generics", "Java Generics in Practice", "42.00");
		Book spring = new Book("book-spring", "Spring Boot Field Notes", Money.usd("35.00"), Category.BOOKS, Set.of("java"),
				"Luis Ortega", "9780000000002", 410);
		GiftCard card = card();
		Catalog<Book> bookShelf = new Catalog<>(List.of(generics));
		BookShelf authored = new BookShelf(List.of(generics, spring));

		List<Product> merged = new ArrayList<>();
		CatalogQueries.copyInto(List.of(generics), merged);
		CatalogQueries.copyInto(List.of(card), merged);

		assertEquals(List.of("Java Generics in Practice"), CatalogQueries.names(bookShelf));
		assertEquals(List.of(generics), authored.byAuthor("Mira Chen"));
		assertFalse(bookShelf.empty());
		assertEquals(2, merged.size());
		assertEquals(2, CatalogQueries.count(merged));
		assertEquals(Money.usd("67.00"), CatalogQueries.listValue(merged));
		assertEquals(List.of(generics), CatalogQueries.sortedBySku(List.of(generics)));
		assertEquals("Corner Shelf Gift Card", CatalogQueries.sortedByName(List.of(card)).get(0).name());

		PricedCatalog<Book> priced = new PricedCatalog<>();
		priced.add(generics);
		assertEquals(1, priced.size());
	}

	@Test
	void undoReversesTheLastAdd() {
		Cart cart = new Cart();
		Book book = book("book-structures", "Data Structures Pocket Guide", "18.00");
		cart.add(book, 2);
		cart.add(book, 1);
		assertTrue(cart.undo());
		Iterator<Cart.Line> iterator = cart.iterator();
		assertEquals(2, iterator.next().quantity());
		assertThrows(UnsupportedOperationException.class, iterator::remove);
		assertTrue(cart.undo());
		assertTrue(cart.isEmpty());
		assertFalse(cart.undo());
	}

	@Test
	void expressJumpsTheDockWhileEmailStaysInCheckoutOrder() {
		List<DockOrder.Job> waiting = new ArrayList<>(List.of(new DockOrder.Job("standard-1", ShippingSpeed.STANDARD, 1),
				new DockOrder.Job("express-1", ShippingSpeed.EXPRESS, 2),
				new DockOrder.Job("standard-2", ShippingSpeed.STANDARD, 3)));
		assertEquals("express-1", take(waiting));
		assertEquals("standard-1", take(waiting));
		assertEquals("standard-2", take(waiting));

		assertEquals("standard-1", MailOrder.next(List.of("standard-1", "express-1")).orElseThrow());
		assertEquals("express-1", MailOrder.next(List.of("express-1")).orElseThrow());
	}

	@Test
	void cardTokensAndMinorUnits() {
		assertEquals(2200, Money.usd("22.00").minorUnits());
		CardTokens.requireShape("tok_visa");
		CardTokens.requireShape("tok_decline");
		assertThrows(IllegalArgumentException.class, () -> CardTokens.requireShape("4242424242424242"));
	}

	private static String take(List<DockOrder.Job> waiting) {
		DockOrder.Job next = DockOrder.next(waiting).orElseThrow();
		waiting.removeIf(job -> job.orderId().equals(next.orderId()));
		return next.orderId();
	}

	private static Book book(String sku, String name, String price) {
		return new Book(sku, name, Money.usd(price), Category.BOOKS, Set.of("java"), "Mira Chen", "9780000000001", 380);
	}

	private static Gadget gadget(String sku, String name, String price) {
		return new Gadget(sku, name, Money.usd(price), Category.GADGETS, Set.of("desk"), 12, 540);
	}

	private static GiftCard card() {
		return new GiftCard("card-25", "Corner Shelf Gift Card", Money.usd("25.00"), Category.GIFT_CARDS, Set.of("gift"), 15);
	}

}
