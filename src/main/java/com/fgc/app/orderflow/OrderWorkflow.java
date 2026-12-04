package com.fgc.app.orderflow;

import io.temporal.workflow.QueryMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/**
 * One fulfillment workflow per order. Kafka starts it. The workflow id is the
 * order id.
 */
@WorkflowInterface
public interface OrderWorkflow {

	@WorkflowMethod
	void fulfill(String orderId);

	@QueryMethod
	PlaceProgress progress();

	/** What checkout is allowed to see before the workflow finishes shipping. */
	record PlaceProgress(String status, String orderId, String errorType, String error) {
	}

}
