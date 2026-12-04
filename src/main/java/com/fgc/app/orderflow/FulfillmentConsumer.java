package com.fgc.app.orderflow;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import com.fgc.app.common.SaleLog;
import com.fgc.app.order.OrderPlaced;

import io.temporal.api.enums.v1.WorkflowIdConflictPolicy;
import io.temporal.api.enums.v1.WorkflowIdReusePolicy;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowExecutionAlreadyStarted;
import io.temporal.client.WorkflowOptions;

/**
 * Reads {@code order.OrderPlaced} and starts one fulfillment workflow whose id
 * is the order id. A redelivery finds that execution and does not start another.
 */
@Component
public class FulfillmentConsumer {

	private final WorkflowClient client;

	public FulfillmentConsumer(WorkflowClient client) {
		this.client = client;
	}

	@KafkaListener(topics = "order.OrderPlaced", groupId = "corner-fulfillment")
	public void onOrderPlaced(@Header(KafkaHeaders.RECEIVED_KEY) String orderId, OrderPlaced placed) {
		String id = orderId == null || orderId.isBlank() ? placed.orderId() : orderId;
		SaleLog.order(id);
		try {
			start(id);
		}
		finally {
			SaleLog.clear();
		}
	}

	public OrderWorkflow start(String orderId) {
		if (orderId == null || orderId.isBlank()) {
			return null;
		}
		OrderWorkflow workflow = client.newWorkflowStub(OrderWorkflow.class, WorkflowOptions.newBuilder()
				.setTaskQueue(TemporalDesk.QUEUE)
				.setWorkflowId(orderId)
				.setWorkflowIdReusePolicy(WorkflowIdReusePolicy.WORKFLOW_ID_REUSE_POLICY_ALLOW_DUPLICATE_FAILED_ONLY)
				.setWorkflowIdConflictPolicy(WorkflowIdConflictPolicy.WORKFLOW_ID_CONFLICT_POLICY_FAIL)
				.build());
		try {
			WorkflowClient.start(workflow::fulfill, orderId);
		}
		catch (WorkflowExecutionAlreadyStarted alreadyRunning) {
			// The first delivery already started this order.
		}
		return workflow;
	}

}
