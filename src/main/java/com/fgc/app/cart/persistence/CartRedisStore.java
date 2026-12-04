package com.fgc.app.cart.persistence;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import com.fgc.app.cart.Cart;
import com.fgc.app.money.Money;

import tools.jackson.databind.json.JsonMapper;

@Repository
public class CartRedisStore {

	private static final Duration TTL = Duration.ofHours(72);
	private static final String PREFIX = "corner-shelf:cart:";

	private final StringRedisTemplate redis;
	private final JsonMapper json = JsonMapper.builder().build();

	public CartRedisStore(StringRedisTemplate redis) {
		this.redis = redis;
	}

	public void save(Cart cart) {
		Document document = Document.from(cart);
		redis.opsForValue().set(key(cart.id()), json.writeValueAsString(document), TTL);
	}

	public void delete(String id) {
		redis.delete(key(id));
	}

	public Optional<Cart> find(String id) {
		String raw = redis.opsForValue().get(key(id));
		if (raw == null) {
			return Optional.empty();
		}
		Document document = json.readValue(raw, Document.class);
		Cart cart = new Cart(document.id());
		List<Cart.CapturedLine> lines = new ArrayList<>();
		for (LineDocument line : document.lines()) {
			lines.add(new Cart.CapturedLine(line.sku(), line.name(), Money.usd(line.listPrice()), line.quantity()));
		}
		List<Cart.UndoCommand> undos = new ArrayList<>();
		for (UndoDocument undo : document.undos()) {
			undos.add(new Cart.UndoCommand(undo.sku(), undo.quantity(), Cart.UndoKind.valueOf(undo.kind())));
		}
		cart.restore(lines, undos);
		redis.expire(key(id), TTL);
		return Optional.of(cart);
	}

	private static String key(String id) {
		return PREFIX + id;
	}

	private record Document(String id, List<LineDocument> lines, List<UndoDocument> undos) {

		private static Document from(Cart cart) {
			List<LineDocument> lines = cart.capture().stream()
					.map(line -> new LineDocument(line.sku(), line.name(), line.listPrice().amount().toPlainString(),
							line.quantity()))
					.toList();
			List<UndoDocument> undos = cart.undoLog().stream()
					.map(undo -> new UndoDocument(undo.sku(), undo.quantity(), undo.kind().name()))
					.toList();
			return new Document(cart.id(), lines, undos);
		}
	}

	private record LineDocument(String sku, String name, String listPrice, int quantity) {
	}

	private record UndoDocument(String sku, int quantity, String kind) {
	}

}
