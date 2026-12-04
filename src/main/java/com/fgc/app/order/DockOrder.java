package com.fgc.app.order;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;

/** Express before standard, then earlier checkout. Built for one ship call. */
public final class DockOrder {

	private DockOrder() {
	}

	public static Optional<Job> next(List<Job> unshipped) {
		if (unshipped.isEmpty()) {
			return Optional.empty();
		}
		PriorityQueue<Job> dock = new PriorityQueue<>(Comparator.comparingInt((Job job) -> job.speed().dockRank())
				.reversed()
				.thenComparingLong(Job::sequence)
				.thenComparing(Job::orderId));
		dock.addAll(unshipped);
		return Optional.of(dock.remove());
	}

	public record Job(String orderId, ShippingSpeed speed, long sequence) {
	}

}
