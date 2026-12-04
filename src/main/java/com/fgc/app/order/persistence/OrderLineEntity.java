package com.fgc.app.order.persistence;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_line")
@IdClass(OrderLineId.class)
public class OrderLineEntity {

	@Id
	@Column(name = "order_id")
	private String orderId;

	@Id
	@Column(name = "line_no")
	private int lineNo;

	private String sku;

	private String name;

	private int quantity;

	@Column(name = "list_price")
	private BigDecimal listPrice;

	@Column(name = "sale_price")
	private BigDecimal salePrice;

	protected OrderLineEntity() {
	}

	public OrderLineEntity(String orderId, int lineNo, String sku, String name, int quantity, BigDecimal listPrice,
			BigDecimal salePrice) {
		this.orderId = orderId;
		this.lineNo = lineNo;
		this.sku = sku;
		this.name = name;
		this.quantity = quantity;
		this.listPrice = listPrice;
		this.salePrice = salePrice;
	}

	public String getOrderId() {
		return orderId;
	}

	public String getSku() {
		return sku;
	}

	public String getName() {
		return name;
	}

	public int getQuantity() {
		return quantity;
	}

	public BigDecimal getListPrice() {
		return listPrice;
	}

	public BigDecimal getSalePrice() {
		return salePrice;
	}

}
