package com.fgc.app.orderflow;

import java.time.Duration;

import com.fgc.app.orderflow.OrderWorkflow.PlaceProgress;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Workflow;

/**
 * Kafka starts this workflow after the order commits. Checkout has already
 * authorized the card. This workflow ships and captures.
 */
public class OrderWorkflowImpl implements OrderWorkflow {

	private final OrderActivities activities = Workflow.newActivityStub(OrderActivities.class, ActivityOptions.newBuilder()
			.setStartToCloseTimeout(Duration.ofSeconds(80)) // Stripe Java DEFAULT_READ_TIMEOUT
			.setRetryOptions(RetryOptions.newBuilder()
					.setMaximumAttempts(8)
					.setInitialInterval(Duration.ofMillis(200))
					.setBackoffCoefficient(2.0)
					.setDoNotRetry(IllegalStateException.class.getName())
					.build())
			.build());

	private String status = "STARTING";
	private String orderId;

	@Override
	public void fulfill(String orderId) {
		this.orderId = orderId;
		activities.ship(orderId);
		this.status = "SHIPPED";
	}

	@Override
	public PlaceProgress progress() {
		return new PlaceProgress(status, orderId, null, null);
	}

}
