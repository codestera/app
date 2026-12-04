package com.fgc.app.order;

import org.springframework.stereotype.Component;

import com.fgc.app.money.Money;

/**
 * Prints a receipt with a local class. {@code Layout} exists only for the
 * duration of {@link #print(Order)} and can see the order parameter.
 */
@Component
public class ReceiptPrinter {

	public String print(Order order) {
		class Layout {

			private final StringBuilder text = new StringBuilder();

			Layout header() {
				text.append("CORNER SHELF\n");
				text.append("Order ").append(order.id()).append('\n');
				text.append("For ").append(order.email()).append('\n');
				return this;
			}

			Layout lines() {
				for (Order.Line line : order.lines()) {
					text.append(line.quantity()).append(" x ").append(line.name());
					text.append("  ").append(line.lineTotal());
					Money saved = line.listPrice().minus(line.salePrice()).times(line.quantity());
					if (saved.compareTo(Money.zeroUsd()) > 0) {
						text.append("  (saved ").append(saved).append(')');
					}
					text.append('\n');
				}
				return this;
			}

			String finish() {
				text.append("Merchandise ").append(order.merchandiseTotal()).append('\n');
				text.append("Shipping ").append(order.shippingFee()).append('\n');
				text.append("Total ").append(order.total()).append('\n');
				text.append("Ship ").append(order.speed()).append('\n');
				return text.toString();
			}

		}
		return new Layout().header().lines().finish();
	}

}
