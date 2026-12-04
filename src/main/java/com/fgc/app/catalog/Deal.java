package com.fgc.app.catalog;

import com.fgc.app.money.Money;

/**
 * A discountable product and the money the shop would take off it. The type
 * parameter has a class bound and two interface bounds.
 */
public record Deal<T extends Product & Discountable & Shippable>(T product, Money listPrice, Money salePrice,
		Money savings, String label) {
}
