package com.fgc.app.observe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Publishes the shop's error-budget ratio, which is {@code 1 - availability}.
 * Burn-rate pages multiply the workbook rates by this gauge. It is absent
 * until {@code corner.slo.error-budget} is set, so no target is invented here.
 */
@Component
class SloBudget {

	SloBudget(MeterRegistry registry, @Value("${corner.slo.error-budget:}") String budget) {
		if (budget == null || budget.isBlank()) {
			return;
		}
		double ratio = Double.parseDouble(budget);
		Gauge.builder("corner.slo.error.budget.ratio", () -> ratio).register(registry);
	}

}
