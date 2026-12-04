package com.fgc.app.cart;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import com.fgc.app.catalog.Product;
import com.fgc.app.common.Identifiable;
import com.fgc.app.common.SkuQuantity;
import com.fgc.app.money.Money;

/**
 * A customer's cart. Lines are an inner class because a line only makes sense
 * on this cart. Undo is a {@link Deque} used as a stack: push the latest add,
 * pop it to reverse. The stack stores commands so Redis can save them; each
 * command is applied by a lambda.
 */
public final class Cart implements Identifiable<String>, Iterable<Cart.Line> {

	private final String id;
	private final List<Line> lines = new ArrayList<>();
	private final Deque<UndoCommand> undoLog = new ArrayDeque<>();
	private final Deque<UndoAction> undoStack = new ArrayDeque<>();

	public Cart() {
		this(UUID.randomUUID().toString());
	}

	public Cart(String id) {
		this.id = id;
	}

	@Override
	public String id() {
		return id;
	}

	public void add(Product product, int quantity) {
		if (quantity < 1) {
			throw new IllegalArgumentException("Quantity must be at least 1");
		}
		Line existing = find(product.id());
		if (existing == null) {
			Line created = new Line(product.id(), product.name(), product.listPrice(), quantity);
			lines.add(created);
			remember(new UndoCommand(product.id(), quantity, UndoKind.REMOVE));
		}
		else {
			existing.increase(quantity);
			remember(new UndoCommand(product.id(), quantity, UndoKind.DECREASE));
		}
	}

	/**
	 * Value copy taken under the cart lock. Callers can price these lines
	 * without holding the cart, so catalog lookups and cart updates cannot deadlock.
	 */
	public List<CapturedLine> capture() {
		List<CapturedLine> copy = new ArrayList<>();
		Iterator<Line> iterator = new ActiveLineIterator();
		while (iterator.hasNext()) {
			Line line = iterator.next();
			copy.add(new CapturedLine(line.sku(), line.name(), line.listPrice(), line.quantity()));
		}
		return List.copyOf(copy);
	}

	/** Oldest command first, which is the order Redis stores and restore replays. */
	public List<UndoCommand> undoLog() {
		return List.copyOf(undoLog.reversed());
	}

	public void restore(List<CapturedLine> savedLines, List<UndoCommand> undosOldestFirst) {
		lines.clear();
		undoLog.clear();
		undoStack.clear();
		for (CapturedLine saved : savedLines) {
			lines.add(new Line(saved.sku(), saved.name(), saved.listPrice(), saved.quantity()));
		}
		for (UndoCommand command : undosOldestFirst) {
			remember(command);
		}
	}

	public boolean undo() {
		if (undoStack.isEmpty()) {
			return false;
		}
		undoLog.pop();
		undoStack.pop().undo();
		return true;
	}

	public void clear() {
		lines.clear();
		undoLog.clear();
		undoStack.clear();
	}

	public boolean isEmpty() {
		return lines.isEmpty();
	}

	@Override
	public Iterator<Line> iterator() {
		return new ActiveLineIterator();
	}

	private void remember(UndoCommand command) {
		undoLog.push(command);
		undoStack.push(() -> apply(command));
	}

	private void apply(UndoCommand command) {
		Line existing = find(command.sku());
		switch (command.kind()) {
			case REMOVE -> {
				if (existing != null) {
					lines.remove(existing);
				}
			}
			case DECREASE -> {
				if (existing == null) {
					return;
				}
				existing.increase(-command.quantity());
				if (existing.quantity() == 0) {
					lines.remove(existing);
				}
			}
		}
	}

	private Line find(String sku) {
		for (Line line : lines) {
			if (line.sku.equals(sku)) {
				return line;
			}
		}
		return null;
	}

	/** A live row. Non-static so it can see this cart's id. */
	public final class Line implements SkuQuantity {

		private final String sku;
		private final String name;
		private final Money listPrice;
		private int quantity;

		private Line(String sku, String name, Money listPrice, int quantity) {
			this.sku = sku;
			this.name = name;
			this.listPrice = listPrice;
			this.quantity = quantity;
		}

		@Override
		public String sku() {
			return sku;
		}

		public String name() {
			return name;
		}

		public Money listPrice() {
			return listPrice;
		}

		@Override
		public int quantity() {
			return quantity;
		}

		public String cartId() {
			return Cart.this.id;
		}

		private void increase(int by) {
			int next = quantity + by;
			if (next < 0) {
				throw new IllegalArgumentException("Quantity cannot be negative");
			}
			quantity = next;
		}

	}

	/** Single-method undo action. Each add stores a lambda. */
	@FunctionalInterface
	private interface UndoAction {

		void undo();

	}

	public enum UndoKind {

		REMOVE,
		DECREASE

	}

	/** Command stored in Redis. A lambda applies it when the cart is loaded again. */
	public record UndoCommand(String sku, int quantity, UndoKind kind) {
	}

	/** Static nested value. A captured line does not keep the live cart row. */
	public record CapturedLine(String sku, String name, Money listPrice, int quantity) implements SkuQuantity {
	}

	private final class ActiveLineIterator implements Iterator<Line> {

		private int cursor;

		@Override
		public boolean hasNext() {
			return cursor < lines.size();
		}

		@Override
		public Line next() {
			if (!hasNext()) {
				throw new NoSuchElementException();
			}
			return lines.get(cursor++);
		}

		@Override
		public void remove() {
			throw new UnsupportedOperationException("Cart lines are removed with undo");
		}

	}

}
