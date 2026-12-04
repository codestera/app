package com.fgc.app.order;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fgc.app.money.Money;
import com.fgc.app.order.persistence.OrderEntity;
import com.fgc.app.order.persistence.OrderLineEntity;
import com.fgc.app.order.persistence.OrderLineRepository;
import com.fgc.app.order.persistence.OrderRepository;

@Service
public class OrderBook {

	private final OrderRepository orders;
	private final OrderLineRepository lines;

	public OrderBook(OrderRepository orders, OrderLineRepository lines) {
		this.orders = orders;
		this.lines = lines;
	}

	public void save(Order order) {
		OrderEntity entity = orders.findById(order.id()).orElse(null);
		if (entity == null) {
			entity = new OrderEntity(order.id(), order.email(), order.speed().name(), order.status().name(),
					order.shippingFee().amount(), order.shippingFee().currency(), order.receipt(), order.receiptSent(),
					order.placedAt(), order.paymentId(), order.paymentStatus(), order.phone(), order.shipName(),
					order.shipLine1(), order.shipCity(), order.shipRegion(), order.shipPostal(), order.trackingNumber());
			entity.setPaymentToken(order.paymentToken());
			orders.save(entity);
			int lineNo = 0;
			List<OrderLineEntity> stored = new ArrayList<>();
			for (Order.Line line : order.lines()) {
				stored.add(new OrderLineEntity(order.id(), lineNo++, line.sku(), line.name(), line.quantity(),
						line.listPrice().amount(), line.salePrice().amount()));
			}
			lines.saveAll(stored);
			return;
		}
		entity.setStatus(order.status().name());
		entity.setReceipt(order.receipt());
		entity.setReceiptSent(order.receiptSent());
		entity.setPaymentId(order.paymentId());
		entity.setPaymentStatus(order.paymentStatus());
		entity.setPaymentToken(order.paymentToken());
		entity.setTrackingNumber(order.trackingNumber());
	}

	public Order lock(String id) {
		return orders.lock(id).map(this::toShop)
				.orElseThrow(() -> new IllegalStateException("Order " + id + " is missing"));
	}

	public Optional<Order> findById(String id) {
		return orders.findById(id).map(this::toShop);
	}

	public List<Order> placedOldestFirst() {
		List<OrderEntity> entities = orders.placedOldestFirst();
		if (entities.isEmpty()) {
			return List.of();
		}
		List<String> ids = entities.stream().map(OrderEntity::getId).toList();
		Map<String, List<OrderLineEntity>> byOrder = new LinkedHashMap<>();
		for (OrderLineEntity line : lines.findByOrderIdInOrderByOrderIdAscLineNoAsc(ids)) {
			byOrder.computeIfAbsent(line.getOrderId(), id -> new ArrayList<>()).add(line);
		}
		return entities.stream()
				.map(entity -> toShop(entity, byOrder.getOrDefault(entity.getId(), List.of())))
				.toList();
	}

	private Order toShop(OrderEntity entity) {
		return toShop(entity, lines.findByOrderIdOrderByLineNo(entity.getId()));
	}

	private Order toShop(OrderEntity entity, List<OrderLineEntity> stored) {
		List<Order.Line> shopLines = stored.stream()
				.map(line -> new Order.Line(line.getSku(), line.getName(), line.getQuantity(), Money.usd(line.getListPrice()),
						Money.usd(line.getSalePrice())))
				.toList();
		return Order.restore(entity.getId(), entity.getEmail(), ShippingSpeed.valueOf(entity.getSpeed()),
				Money.usd(entity.getShippingFee()), entity.getPlacedAt(), OrderStatus.valueOf(entity.getStatus()),
				entity.getReceipt(), entity.isReceiptSent(), shopLines, entity.getPaymentId(), entity.getPaymentStatus(),
				entity.getPhone(), entity.getShipName(), entity.getShipLine1(), entity.getShipCity(), entity.getShipRegion(),
				entity.getShipPostal(), entity.getTrackingNumber(), entity.getPaymentToken());
	}

}
