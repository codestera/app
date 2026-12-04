package com.fgc.app.inventory.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "stock")
@IdClass(StockId.class)
public class StockEntity {

	@Id
	private String sku;

	@Id
	private int bucket;

	private int quantity;

	protected StockEntity() {
	}

	public StockEntity(String sku, int bucket, int quantity) {
		this.sku = sku;
		this.bucket = bucket;
		this.quantity = quantity;
	}

	public String getSku() {
		return sku;
	}

	public int getBucket() {
		return bucket;
	}

	public int getQuantity() {
		return quantity;
	}

	public void setQuantity(int quantity) {
		this.quantity = quantity;
	}

}
