package com.fgc.app.catalog.persistence.jpa;

import java.math.BigDecimal;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("gadget")
public class GadgetEntity extends ProductEntity {

	@Column(name = "warranty_months")
	private Integer warrantyMonths;

	protected GadgetEntity() {
	}

	public GadgetEntity(String sku, String name, BigDecimal priceAmount, String currency, String category, int weightGrams,
			Set<String> tags, int warrantyMonths) {
		super(sku, name, priceAmount, currency, category, weightGrams, tags);
		this.warrantyMonths = warrantyMonths;
	}

	public int getWarrantyMonths() {
		return warrantyMonths;
	}

}
