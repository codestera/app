package com.fgc.app.cart;

import java.util.concurrent.locks.Lock;
import java.util.function.Function;

import org.springframework.stereotype.Service;

import com.google.common.util.concurrent.Striped;

import com.fgc.app.cart.persistence.CartRedisStore;
import com.fgc.app.catalog.Product;
import com.fgc.app.catalog.CatalogService;
import com.fgc.app.common.NotFoundException;
import com.fgc.app.common.OutOfStockException;
import com.fgc.app.inventory.Inventory;

@Service
public class CartService {

	/** Fixed stripes. The same cart id always hashes to the same lock. The set does not grow with cart ids. */
	private static final int STRIPES = 64;

	private final CartRedisStore store;
	private final CatalogService catalog;
	private final Inventory inventory;
	private final Striped<Lock> locks = Striped.lock(STRIPES);

	public CartService(CartRedisStore store, CatalogService catalog, Inventory inventory) {
		this.store = store;
		this.catalog = catalog;
		this.inventory = inventory;
	}

	public Cart create() {
		Cart cart = new Cart();
		store.save(cart);
		return cart;
	}

	public Cart require(String id) {
		return store.find(id).orElseThrow(() -> new NotFoundException("Cart " + id + " was not found"));
	}

	public Cart add(String cartId, String sku, int quantity) {
		if (sku == null || sku.isBlank()) {
			throw new IllegalArgumentException("sku is required");
		}
		if (quantity < 1) {
			throw new IllegalArgumentException("Quantity must be at least 1");
		}
		Product product = catalog.require(sku);
		return update(cartId, cart -> {
			int already = 0;
			for (Cart.Line line : cart) {
				if (line.sku().equals(sku)) {
					already = line.quantity();
				}
			}
			int requested = already + quantity;
			int onHand = inventory.available(sku);
			if (requested > onHand) {
				throw new OutOfStockException(sku, requested, onHand);
			}
			cart.add(product, quantity);
			return cart;
		});
	}

	public Cart undo(String cartId) {
		return update(cartId, cart -> {
			if (!cart.undo()) {
				throw new IllegalArgumentException("Nothing to undo");
			}
			return cart;
		});
	}

	/**
	 * The catalog is read before this lock is taken, so checkout can price a
	 * snapshot without waiting on an add, and an add cannot wait on checkout
	 * while checkout waits on the catalog.
	 */
	public <T> T update(String cartId, Function<Cart, T> work) {
		Lock lock = locks.get(cartId);
		lock.lock();
		try {
			Cart cart = require(cartId);
			T result = work.apply(cart);
			store.save(cart);
			return result;
		}
		finally {
			lock.unlock();
		}
	}

	/** Checkout commits stock in Postgres, then drops the Redis cart if it is empty. */
	public <T> T finishCheckout(String cartId, Function<Cart, T> work) {
		Lock lock = locks.get(cartId);
		lock.lock();
		try {
			Cart cart = require(cartId);
			T result = work.apply(cart);
			if (cart.isEmpty() && cart.undoLog().isEmpty()) {
				store.delete(cart.id());
			}
			else {
				store.save(cart);
			}
			return result;
		}
		finally {
			lock.unlock();
		}
	}

}
