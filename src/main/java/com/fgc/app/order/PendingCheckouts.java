package com.fgc.app.order;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.fgc.app.common.NotFoundException;
import com.fgc.app.order.persistence.PendingCheckoutEntity;
import com.fgc.app.order.persistence.PendingCheckoutRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class PendingCheckouts {

	private final PendingCheckoutRepository pending;
	private final TransactionTemplate transactions;
	private final JsonMapper json = JsonMapper.builder().build();

	public PendingCheckouts(PendingCheckoutRepository pending, PlatformTransactionManager transactions) {
		this.pending = pending;
		this.transactions = new TransactionTemplate(transactions);
	}

	public void hold(String chargeId, String email, String idempotencyKey, String cartId, ShippingSpeed speed,
			String token, ShipAddress destination, List<Order.Line> lines) {
		String body = json.writeValueAsString(lines.stream()
				.map(line -> new StoredLine(line.sku(), line.name(), line.quantity(), line.listPrice().amount().toString(),
						line.salePrice().amount().toString()))
				.toList());
		transactions.executeWithoutResult(status -> {
			if (pending.existsById(chargeId)) {
				return;
			}
			pending.save(new PendingCheckoutEntity(chargeId, email, idempotencyKey, cartId, speed.name(), token,
					destination.phone(), destination.name(), destination.line1(), destination.city(), destination.region(),
					destination.postalCode(), body));
		});
	}

	public Held require(String chargeId) {
		PendingCheckoutEntity row = pending.findById(chargeId)
				.orElseThrow(() -> new NotFoundException("No checkout is waiting on " + chargeId));
		List<Order.Line> lines = new java.util.ArrayList<>();
		for (JsonNode node : json.readTree(row.getLinesJson())) {
			lines.add(line(node));
		}
		return new Held(row.getEmail(), row.getIdempotencyKey(), row.getCartId(), ShippingSpeed.valueOf(row.getSpeed()),
				row.getPaymentToken(),
				new ShipAddress(row.getShipName(), row.getShipLine1(), row.getShipCity(), row.getShipRegion(),
						row.getShipPostal(), row.getPhone()),
				lines);
	}

	public void done(String chargeId) {
		transactions.executeWithoutResult(status -> pending.deleteById(chargeId));
	}

	private Order.Line line(JsonNode node) {
		return new Order.Line(node.path("sku").asString(), node.path("name").asString(), node.path("quantity").asInt(),
				com.fgc.app.money.Money.usd(node.path("listPrice").asString()),
				com.fgc.app.money.Money.usd(node.path("salePrice").asString()));
	}

	public record Held(String email, String idempotencyKey, String cartId, ShippingSpeed speed, String token,
			ShipAddress destination, List<Order.Line> lines) {
	}

	private record StoredLine(String sku, String name, int quantity, String listPrice, String salePrice) {
	}

}
