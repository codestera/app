package com.fgc.app.catalog.persistence.jpa;

import java.math.BigDecimal;
import java.util.Set;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("gift-card")
public class GiftCardEntity extends ProductEntity {

	protected GiftCardEntity() {
	}

	public GiftCardEntity(String sku, String name, BigDecimal priceAmount, String currency, String category, int weightGrams,
			Set<String> tags) {
		super(sku, name, priceAmount, currency, category, weightGrams, tags);
	}

}
