package com.fgc.app.order;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fgc.app.order.persistence.FulfillmentJobEntity;
import com.fgc.app.order.persistence.FulfillmentJobRepository;

@Service
public class FulfillmentBoard {

	private final FulfillmentJobRepository jobs;

	public FulfillmentBoard(FulfillmentJobRepository jobs) {
		this.jobs = jobs;
	}

	public void accept(String orderId, ShippingSpeed speed, long sequence) {
		jobs.save(new FulfillmentJobEntity(orderId, speed.dockRank(), sequence));
	}

	/** The next unshipped job, express before standard. Does not mark it shipped. */
	@Transactional
	public Optional<String> nextId() {
		return DockOrder.next(jobs.lockUnshipped().stream()
				.map(job -> new DockOrder.Job(job.getOrderId(), speed(job.getDockRank()), job.getSequenceNo()))
				.toList()).map(DockOrder.Job::orderId);
	}

	public void block(String orderId) {
		lock(orderId).setBlocked(true);
	}

	public FulfillmentJobEntity lock(String orderId) {
		return jobs.lockById(orderId)
				.orElseThrow(() -> new IllegalStateException("Fulfillment job " + orderId + " is missing"));
	}

	public int waiting() {
		return Math.toIntExact(jobs.countByShippedFalseAndBlockedFalse());
	}

	private static ShippingSpeed speed(int dockRank) {
		for (ShippingSpeed candidate : ShippingSpeed.values()) {
			if (candidate.dockRank() == dockRank) {
				return candidate;
			}
		}
		throw new IllegalStateException("Unknown dock rank " + dockRank);
	}

}
