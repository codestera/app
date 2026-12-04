package com.fgc.app.inventory.persistence;

import java.io.Serializable;
import java.util.Objects;

public class StockId implements Serializable {

	private String sku;

	private int bucket;

	public StockId() {
	}

	public StockId(String sku, int bucket) {
		this.sku = sku;
		this.bucket = bucket;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof StockId id)) {
			return false;
		}
		return bucket == id.bucket && Objects.equals(sku, id.sku);
	}

	@Override
	public int hashCode() {
		return Objects.hash(sku, bucket);
	}

}
