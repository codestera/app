package com.fgc.app.shop.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fgc.app.catalog.CatalogService;
import com.fgc.app.catalog.RecentViews;
import com.fgc.app.customer.CustomerDirectory;
import com.fgc.app.inventory.Inventory;
import com.fgc.app.order.FulfillmentBoard;
import com.fgc.app.order.ReceiptOutbox;

import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api")
public class ShopController {

	private final CatalogService catalog;
	private final Inventory inventory;
	private final CustomerDirectory customers;
	private final FulfillmentBoard fulfillment;
	private final ReceiptOutbox outbox;
	private final RecentViews recentViews;

	public ShopController(CatalogService catalog, Inventory inventory, CustomerDirectory customers,
			FulfillmentBoard fulfillment, ReceiptOutbox outbox, RecentViews recentViews) {
		this.catalog = catalog;
		this.inventory = inventory;
		this.customers = customers;
		this.fulfillment = fulfillment;
		this.outbox = outbox;
		this.recentViews = recentViews;
	}

	@GetMapping("/shop")
	public ShopSnapshot shop(HttpSession session) {
		return new ShopSnapshot(catalog.productCount(), catalog.categoryCount(), catalog.tagCount(),
				catalog.assortmentValue().toString(), catalog.stockValue().toString(), catalog.categoryNames(),
				catalog.tags(), recentViews.list(session), inventory.snapshot(), customers.size(), fulfillment.waiting(),
				outbox.waiting());
	}

}
