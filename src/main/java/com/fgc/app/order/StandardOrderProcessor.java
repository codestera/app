package com.fgc.app.order;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.fgc.app.catalog.CatalogService;
import com.fgc.app.customer.CustomerDirectory;
import com.fgc.app.inventory.Inventory;
import com.fgc.app.money.Money;
import com.fgc.app.pricing.PriceEngine;

@Component
public class StandardOrderProcessor extends OrderProcessor {

	public StandardOrderProcessor(CatalogService catalog, Inventory inventory, PriceEngine prices, OrderBook orders,
			FulfillmentBoard fulfillment, ReceiptOutbox outbox, ReceiptPrinter receipts, CustomerDirectory customers,
			ApplicationEventPublisher events, CheckoutClaims claims) {
		super(catalog, inventory, prices, orders, fulfillment, outbox, receipts, customers, events, claims);
	}

	@Override
	protected ShippingSpeed speed() {
		return ShippingSpeed.STANDARD;
	}

	@Override
	protected Money shippingFee() {
		return Money.usd("4.00");
	}

}
