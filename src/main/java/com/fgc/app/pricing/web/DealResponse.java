package com.fgc.app.pricing.web;

import com.fgc.app.catalog.Deal;
import com.fgc.app.catalog.Product;

public record DealResponse(String sku, String name, String listPrice, String salePrice, String savings, String discount) {

	public static DealResponse from(Deal<? extends Product> deal) {
		return new DealResponse(deal.product().id(), deal.product().name(), deal.listPrice().toString(),
				deal.salePrice().toString(), deal.savings().toString(), deal.label());
	}

}
