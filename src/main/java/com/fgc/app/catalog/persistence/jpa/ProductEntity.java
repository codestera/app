package com.fgc.app.catalog.persistence.jpa;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "product")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "product_type", discriminatorType = DiscriminatorType.STRING)
public abstract class ProductEntity {

	@Id
	private String sku;

	private String name;

	@Column(name = "price_amount")
	private BigDecimal priceAmount;

	@Column(length = 3)
	private String currency;

	private String category;

	@Column(name = "weight_grams")
	private int weightGrams;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "product_tag", joinColumns = @JoinColumn(name = "sku"))
	@Column(name = "tag")
	private Set<String> tags = new HashSet<>();

	protected ProductEntity() {
	}

	protected ProductEntity(String sku, String name, BigDecimal priceAmount, String currency, String category,
			int weightGrams, Set<String> tags) {
		this.sku = sku;
		this.name = name;
		this.priceAmount = priceAmount;
		this.currency = currency;
		this.category = category;
		this.weightGrams = weightGrams;
		this.tags = tags;
	}

	public String getSku() {
		return sku;
	}

	public String getName() {
		return name;
	}

	public BigDecimal getPriceAmount() {
		return priceAmount;
	}

	public String getCurrency() {
		return currency;
	}

	public String getCategory() {
		return category;
	}

	public int getWeightGrams() {
		return weightGrams;
	}

	public Set<String> getTags() {
		return tags;
	}

}
