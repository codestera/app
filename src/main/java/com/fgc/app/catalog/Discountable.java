package com.fgc.app.catalog;

import com.fgc.app.money.Money;

/**
 * A product the price engine is allowed to discount. Gift cards stay out of
 * this interface on purpose. {@link Product} itself does not implement it;
 * {@link Book} and {@link Gadget} do, and they satisfy {@link #listPrice()}
 * with the method inherited from {@code Product}.
 */
public interface Discountable {

	Money listPrice();

}
