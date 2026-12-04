package com.fgc.app.pricing;

import com.fgc.app.catalog.Product;
import com.fgc.app.money.Money;

/**
 * Three abstract methods, so a one-off rule is an anonymous class rather than
 * a lambda. Lambdas need a functional interface (one abstract method).
 */
public interface DiscountRule {

	boolean appliesTo(Product product, Money listPrice);

	Money apply(Product product, Money listPrice);

	String label();

}
