package com.fgc.app.orderflow;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;

class OrderWorkflowTest {

	@Test
	void oneOrderIsShipped() throws Exception {
		try (TestWorkflowEnvironment env = TestWorkflowEnvironment.newInstance()) {
			Worker worker = env.newWorker(TemporalDesk.QUEUE);
			worker.registerWorkflowImplementationTypes(OrderWorkflowImpl.class);
			Script activities = new Script();
			worker.registerActivitiesImplementations(activities);
			env.start();
			OrderWorkflow workflow = env.getWorkflowClient().newWorkflowStub(OrderWorkflow.class, options("order-1"));
			WorkflowClient.start(workflow::fulfill, "order-1");
			WorkflowStub.fromTyped(workflow).getResult(10, TimeUnit.SECONDS, Void.class);
			assertEquals(List.of("ship:order-1"), activities.calls);
			assertEquals("SHIPPED", workflow.progress().status());
		}
	}

	@Test
	void consumerStartsOneWorkflowForAnOrder() throws Exception {
		try (TestWorkflowEnvironment env = TestWorkflowEnvironment.newInstance()) {
			Worker worker = env.newWorker(TemporalDesk.QUEUE);
			worker.registerWorkflowImplementationTypes(OrderWorkflowImpl.class);
			Script activities = new Script();
			worker.registerActivitiesImplementations(activities);
			env.start();
			FulfillmentConsumer consumer = new FulfillmentConsumer(env.getWorkflowClient());
			OrderWorkflow workflow = consumer.start("order-1");
			consumer.start("order-1");
			WorkflowStub.fromTyped(workflow).getResult(10, TimeUnit.SECONDS, Void.class);
			assertEquals(List.of("ship:order-1"), activities.calls);
		}
	}

	private static WorkflowOptions options(String workflowId) {
		return WorkflowOptions.newBuilder().setTaskQueue(TemporalDesk.QUEUE).setWorkflowId(workflowId).build();
	}

	private static final class Script implements OrderActivities {

		private final List<String> calls = new ArrayList<>();

		@Override
		public synchronized void ship(String orderId) {
			calls.add("ship:" + orderId);
		}

	}

}
