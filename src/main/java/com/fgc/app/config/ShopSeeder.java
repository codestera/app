package com.fgc.app.config;

import java.util.Set;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fgc.app.catalog.Book;
import com.fgc.app.catalog.CatalogService;
import com.fgc.app.catalog.Category;
import com.fgc.app.catalog.Gadget;
import com.fgc.app.catalog.GiftCard;
import com.fgc.app.money.Money;

@Configuration
public class ShopSeeder {

	@Bean
	ApplicationRunner seedCatalog(CatalogService catalog) {
		return args -> {
			if (catalog.productCount() == 0) {
				catalog.add(new Book("book-generics", "Java Generics in Practice", Money.usd("42.00"), Category.BOOKS,
						Set.of("java", "generics"), "Mira Chen", "9780000000001", 380), 5);
				catalog.add(new Book("book-spring", "Spring Boot Field Notes", Money.usd("35.00"), Category.BOOKS,
						Set.of("java", "spring"), "Luis Ortega", "9780000000002", 410), 5);
				catalog.add(new Book("book-structures", "Data Structures Pocket Guide", Money.usd("18.00"), Category.BOOKS,
						Set.of("java", "collections"), "Nora Blake", "9780000000003", 220), 5);
				catalog.add(new Gadget("gadget-lamp", "USB-C Desk Lamp", Money.usd("24.00"), Category.GADGETS,
						Set.of("desk", "lighting"), 12, 540), 5);
				catalog.add(new Gadget("gadget-keypad", "Mechanical Keypad", Money.usd("79.00"), Category.GADGETS,
						Set.of("desk", "input"), 24, 680), 5);
				catalog.add(new GiftCard("card-25", "Corner Shelf Gift Card", Money.usd("25.00"), Category.GIFT_CARDS,
						Set.of("gift"), 15), 5);
			}
			catalog.reindex();
		};
	}

}
