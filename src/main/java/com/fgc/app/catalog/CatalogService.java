package com.fgc.app.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;

import com.fgc.app.catalog.persistence.jpa.ProductEntityRepository;
import com.fgc.app.catalog.persistence.jpa.ProductMapper;
import com.fgc.app.catalog.persistence.search.ProductDocument;
import com.fgc.app.catalog.persistence.search.ProductSearchRepository;
import com.fgc.app.common.NotFoundException;
import com.fgc.app.inventory.Inventory;
import com.fgc.app.money.Money;

@Service
public class CatalogService {

	private final ProductEntityRepository products;
	private final ProductSearchRepository search;
	private final ElasticsearchOperations elasticsearch;
	private final Inventory inventory;

	public CatalogService(ProductEntityRepository products, ProductSearchRepository search,
			ElasticsearchOperations elasticsearch, Inventory inventory) {
		this.products = products;
		this.search = search;
		this.elasticsearch = elasticsearch;
		this.inventory = inventory;
	}

	public void add(Product product, int stockCount) {
		products.save(ProductMapper.toEntity(product));
		inventory.receive(product.id(), stockCount);
	}

	public void reindex() {
		IndexOperations index = elasticsearch.indexOps(ProductDocument.class);
		if (!index.exists()) {
			index.createWithMapping();
		}
		search.deleteAll();
		List<ProductDocument> documents = new ArrayList<>();
		for (Product product : all()) {
			documents.add(new ProductDocument(product.id(), product.name(), product.category().name(),
					product.tags().stream().sorted().toList()));
		}
		search.saveAll(documents);
		index.refresh();
	}

	public List<Product> search(String query) {
		if (query == null || query.isBlank()) {
			throw new IllegalArgumentException("q is required");
		}
		SearchHits<ProductDocument> hits = elasticsearch.search(
				new CriteriaQuery(new Criteria("name").matches(query.trim())), ProductDocument.class);
		List<Product> matches = new ArrayList<>();
		for (SearchHit<ProductDocument> hit : hits) {
			matches.add(require(hit.getContent().getSku()));
		}
		matches.sort(Product::compareTo);
		return List.copyOf(matches);
	}

	public Product require(String sku) {
		return products.findById(sku).map(ProductMapper::toShop)
				.orElseThrow(() -> new NotFoundException("Product " + sku + " was not found"));
	}

	public List<Product> list(String sort, Money maxPrice, String tag) {
		List<Product> all = new ArrayList<>(all());
		if (tag != null && !tag.isBlank()) {
			all.removeIf(product -> !product.tags().contains(tag));
		}
		if (maxPrice != null) {
			all = new ArrayList<>(CatalogQueries.pricedUnder(all, maxPrice));
		}
		all.sort(comparator(sort));
		return List.copyOf(all);
	}

	public List<Product> browseFrom(String fromName) {
		if (fromName == null || fromName.isBlank()) {
			throw new IllegalArgumentException("from is required");
		}
		return products.browseFrom(fromName).stream().map(ProductMapper::toShop).toList();
	}

	public List<String> skus() {
		Set<String> ids = new TreeSet<>();
		CatalogQueries.collectIds(all(), ids);
		return List.copyOf(ids);
	}

	public BookShelf books() {
		return new BookShelf(products.books().stream().map(book -> (Book) ProductMapper.toShop(book)).toList());
	}

	public List<Book> booksByAuthor(String author) {
		return books().byAuthor(author);
	}

	public List<Gadget> gadgets() {
		return CatalogQueries.sortedBySku(products.gadgets().stream().map(gadget -> (Gadget) ProductMapper.toShop(gadget)).toList());
	}

	public List<GiftCard> giftCards() {
		return CatalogQueries.sortedByName(
				products.giftCards().stream().map(card -> (GiftCard) ProductMapper.toShop(card)).toList());
	}

	public List<String> bookNames() {
		return CatalogQueries.names(books());
	}

	public List<String> gadgetNames() {
		return CatalogQueries.names(new Catalog<>(gadgets()));
	}

	public List<String> giftCardNames() {
		return CatalogQueries.names(new Catalog<>(giftCards()));
	}

	public List<String> categoryNames() {
		Set<Category> categories = new TreeSet<>();
		for (Product product : all()) {
			categories.add(product.category());
		}
		return CatalogQueries.sortedNaturally(categories).stream().map(Category::name).toList();
	}

	public List<String> tags() {
		Set<String> tags = new TreeSet<>();
		for (Product product : all()) {
			tags.addAll(product.tags());
		}
		return List.copyOf(tags);
	}

	public int productCount() {
		return Math.toIntExact(products.count());
	}

	public int categoryCount() {
		return categoryNames().size();
	}

	public int tagCount() {
		return tags().size();
	}

	public Money assortmentValue() {
		return CatalogQueries.listValue(all());
	}

	public Money stockValue() {
		Map<String, Integer> onHand = inventory.snapshot();
		Money total = Money.zeroUsd();
		for (Product product : all()) {
			total = total.plus(product.listPrice().times(onHand.getOrDefault(product.id(), 0)));
		}
		return total;
	}

	private List<Product> all() {
		return products.findAll().stream().map(ProductMapper::toShop).toList();
	}

	private static java.util.Comparator<Product> comparator(String sort) {
		String key = sort == null || sort.isBlank() ? "sku" : sort;
		return switch (key) {
			case "sku" -> java.util.Comparator.naturalOrder();
			case "name" -> ProductComparators.BY_NAME;
			case "price" -> ProductComparators.BY_PRICE;
			default -> throw new IllegalArgumentException("sort must be sku, name, or price");
		};
	}

}
