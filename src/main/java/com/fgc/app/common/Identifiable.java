package com.fgc.app.common;

/**
 * Something the shop can store and look up. The id type is a parameter so a
 * product sku and an order id can differ later without copying the repository.
 */
public interface Identifiable<ID> {

	ID id();

}
