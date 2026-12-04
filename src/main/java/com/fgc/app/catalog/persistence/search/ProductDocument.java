package com.fgc.app.catalog.persistence.search;

import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;

@Document(indexName = "products")
public class ProductDocument {

	@Id
	private String sku;

	private String name;

	private String category;

	private List<String> tags;

	public ProductDocument() {
	}

	public ProductDocument(String sku, String name, String category, List<String> tags) {
		this.sku = sku;
		this.name = name;
		this.category = category;
		this.tags = tags;
	}

	public String getSku() {
		return sku;
	}

	public String getName() {
		return name;
	}

	public String getCategory() {
		return category;
	}

	public List<String> getTags() {
		return tags;
	}

}
