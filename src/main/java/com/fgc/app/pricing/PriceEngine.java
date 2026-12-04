package com.fgc.app.pricing;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.fgc.app.catalog.Gadget;
import com.fgc.app.catalog.Product;
import com.fgc.app.money.Money;

@Component
public class PriceEngine {

	private static final Money GADGET_MIN = Money.usd("50.00");
	private static final Money GADGET_OFF = Money.usd("5.00");

	private final List<DiscountRule> rules;

	public PriceEngine() {
		rules = List.of(new BookPercentOff(10, Money.usd("30.00")), new DiscountRule() {
			@Override
			public boolean appliesTo(Product product, Money listPrice) {
				return product instanceof Gadget && listPrice.compareTo(GADGET_MIN) >= 0;
			}

			@Override
			public Money apply(Product product, Money listPrice) {
				return listPrice.minus(GADGET_OFF);
			}

			@Override
			public String label() {
				return "Gadget flash sale";
			}
		});
	}

	public Money salePrice(Product product, Money listPrice) {
		for (DiscountRule rule : rules) {
			if (rule.appliesTo(product, listPrice)) {
				return rule.apply(product, listPrice);
			}
		}
		return listPrice;
	}

	public Optional<String> discountLabel(Product product, Money listPrice) {
		for (DiscountRule rule : rules) {
			if (rule.appliesTo(product, listPrice)) {
				return Optional.of(rule.label());
			}
		}
		return Optional.empty();
	}

}
