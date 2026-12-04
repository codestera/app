package com.fgc.app.catalog.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fgc.app.catalog.CatalogService;
import com.fgc.app.catalog.Product;
import com.fgc.app.catalog.RecentViews;
import com.fgc.app.inventory.Inventory;
import com.fgc.app.money.Money;

import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api")
public class CatalogController {

	private final CatalogService catalog;
	private final Inventory inventory;
	private final RecentViews recentViews;

	public CatalogController(CatalogService catalog, Inventory inventory, RecentViews recentViews) {
		this.catalog = catalog;
		this.inventory = inventory;
		this.recentViews = recentViews;
	}

	@GetMapping("/products")
	public List<ProductResponse> products(@RequestParam(name = "sort", required = false) String sort,
			@RequestParam(name = "maxPrice", required = false) String maxPrice,
			@RequestParam(name = "tag", required = false) String tag) {
		return catalog.list(sort, parseMax(maxPrice), tag).stream().map(this::toResponse).toList();
	}

	@GetMapping("/search")
	public List<ProductResponse> search(@RequestParam("q") String query) {
		return catalog.search(query).stream().map(this::toResponse).toList();
	}

	@GetMapping("/products/skus")
	public List<String> skus() {
		return catalog.skus();
	}

	@GetMapping("/products/recent")
	public List<String> recent(HttpSession session) {
		return recentViews.list(session);
	}

	@GetMapping("/products/{sku}")
	public ProductResponse product(@PathVariable String sku, HttpSession session) {
		Product product = catalog.require(sku);
		recentViews.remember(session, sku);
		return toResponse(product);
	}

	@GetMapping("/browse")
	public List<ProductResponse> browse(@RequestParam("from") String from) {
		return catalog.browseFrom(from).stream().map(this::toResponse).toList();
	}

	@GetMapping("/books")
	public List<ProductResponse> books() {
		return catalog.books().items().stream().map(this::toResponse).toList();
	}

	@GetMapping("/books/search")
	public List<ProductResponse> booksByAuthor(@RequestParam("author") String author) {
		return catalog.booksByAuthor(author).stream().map(this::toResponse).toList();
	}

	@GetMapping("/gadgets")
	public List<ProductResponse> gadgets() {
		return catalog.gadgets().stream().map(this::toResponse).toList();
	}

	@GetMapping("/gift-cards")
	public List<ProductResponse> giftCards() {
		return catalog.giftCards().stream().map(this::toResponse).toList();
	}

	@GetMapping("/shelves")
	public ShelvesResponse shelves() {
		return new ShelvesResponse(catalog.bookNames(), catalog.gadgetNames(), catalog.giftCardNames());
	}

	@GetMapping("/categories")
	public List<String> categories() {
		return catalog.categoryNames();
	}

	@GetMapping("/tags")
	public List<String> tags() {
		return catalog.tags();
	}

	private ProductResponse toResponse(Product product) {
		return ProductResponse.from(product, inventory.available(product.id()));
	}

	private static Money parseMax(String maxPrice) {
		if (maxPrice == null || maxPrice.isBlank()) {
			return null;
		}
		try {
			return Money.usd(maxPrice);
		}
		catch (RuntimeException exception) {
			throw new IllegalArgumentException("maxPrice must be a number like 30.00");
		}
	}

}
