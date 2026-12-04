package com.fgc.app.cart.web;

import java.util.ArrayList;
import java.util.List;

import com.fgc.app.cart.Cart;
import com.fgc.app.catalog.Product;
import com.fgc.app.catalog.CatalogService;
import com.fgc.app.money.Money;
import com.fgc.app.pricing.PriceEngine;

public record CartResponse(String id, String merchandiseTotal, List<CartLineResponse> lines) {

	public static CartResponse from(Cart cart, CatalogService catalog, PriceEngine prices) {
		List<CartLineResponse> lines = new ArrayList<>();
		Money total = Money.zeroUsd();
		for (Cart.CapturedLine line : cart.capture()) {
			Product product = catalog.require(line.sku());
			Money sale = prices.salePrice(product, line.listPrice());
			Money lineTotal = sale.times(line.quantity());
			total = total.plus(lineTotal);
			lines.add(new CartLineResponse(line.sku(), line.name(), line.quantity(), line.listPrice().toString(),
					sale.toString(), lineTotal.toString()));
		}
		return new CartResponse(cart.id(), total.toString(), List.copyOf(lines));
	}

	public record CartLineResponse(String sku, String name, int quantity, String listPrice, String salePrice,
			String lineTotal) {
	}

}
