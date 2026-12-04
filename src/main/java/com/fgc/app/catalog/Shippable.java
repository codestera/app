package com.fgc.app.catalog;

/** Physical goods the warehouse can weigh. The envelope rule is a default method. */
public interface Shippable {

	int weightGrams();

	default boolean lightEnoughForEnvelope() {
		return weightGrams() <= 100;
	}

}
