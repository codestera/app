package com.fgc.app.inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fgc.app.common.OutOfStockException;
import com.fgc.app.common.SkuQuantity;
import com.fgc.app.inventory.persistence.StockEntity;
import com.fgc.app.inventory.persistence.StockRepository;

/**
 * On-hand counts. Postgres holds the rows. A sku is spread across at most
 * {@link #BUCKETS} rows, the same number as the Hikari pool, so two orders
 * can lock different rows. Locks stay pessimistic and are taken in bucket
 * order. {@code lock.timeout} of -2 is Hibernate's skip-locked hint: a busy
 * row is left for the order that already holds it.
 */
@Service
public class Inventory {

	static final int BUCKETS = 10;

	private final StockRepository stocks;

	public Inventory(StockRepository stocks) {
		this.stocks = stocks;
	}

	@Transactional
	public void receive(String sku, int quantity) {
		if (quantity < 0) {
			throw new IllegalArgumentException("quantity cannot be negative");
		}
		stocks.deleteBySku(sku);
		int buckets = Math.min(Math.max(quantity, 1), BUCKETS);
		int base = quantity / buckets;
		int extra = quantity % buckets;
		for (int bucket = 0; bucket < buckets; bucket++) {
			int count = base + (bucket < extra ? 1 : 0);
			stocks.save(new StockEntity(sku, bucket, count));
		}
	}

	public int available(String sku) {
		return (int) stocks.onHand(sku);
	}

	@Transactional
	public void reserve(Iterable<? extends SkuQuantity> lines) {
		List<SkuQuantity> ordered = new ArrayList<>();
		lines.forEach(ordered::add);
		ordered.sort(Comparator.comparing(SkuQuantity::sku));
		for (SkuQuantity line : ordered) {
			take(line);
		}
	}

	public Map<String, Integer> snapshot() {
		Map<String, Integer> counts = new TreeMap<>();
		for (StockEntity row : stocks.findAll()) {
			counts.merge(row.getSku(), row.getQuantity(), Integer::sum);
		}
		return counts;
	}

	private void take(SkuQuantity line) {
		List<StockEntity> held = new ArrayList<>(stocks.lockFree(line.sku()));
		if (total(held) < line.quantity()) {
			held = stocks.lockAll(line.sku());
		}
		int have = total(held);
		if (have < line.quantity()) {
			throw new OutOfStockException(line.sku(), line.quantity(), have);
		}
		int need = line.quantity();
		for (StockEntity row : held) {
			if (need == 0) {
				break;
			}
			int take = Math.min(need, row.getQuantity());
			row.setQuantity(row.getQuantity() - take);
			need -= take;
		}
	}

	private static int total(List<StockEntity> rows) {
		int sum = 0;
		for (StockEntity row : rows) {
			sum += row.getQuantity();
		}
		return sum;
	}

}
