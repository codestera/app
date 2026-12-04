package com.fgc.app.common;

/**
 * A line that reserves stock. Cart lines and order lines both implement this,
 * so inventory can accept either without knowing which shelf it came from.
 */
public interface SkuQuantity {

	String sku();

	int quantity();

}
