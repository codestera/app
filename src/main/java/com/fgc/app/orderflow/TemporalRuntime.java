package com.fgc.app.orderflow;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.uber.m3.tally.RootScopeBuilder;
import com.uber.m3.tally.Scope;

import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.opentracingshim.OpenTracingShim;
import io.opentracing.util.GlobalTracer;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.common.reporter.MicrometerClientStatsReporter;
import io.temporal.opentracing.OpenTracingClientInterceptor;
import io.temporal.opentracing.OpenTracingWorkerInterceptor;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import io.temporal.worker.WorkerFactoryOptions;
import io.temporal.worker.WorkerOptions;

@Configuration
class TemporalRuntime {

	@Bean(destroyMethod = "shutdownNow")
	WorkflowServiceStubs temporalStubs(@Value("${corner.temporal.address}") String address, MeterRegistry registry) {
		Scope scope = new RootScopeBuilder()
				.reporter(new MicrometerClientStatsReporter(registry))
				.reportEvery(com.uber.m3.util.Duration.ofSeconds(10));
		return WorkflowServiceStubs.newServiceStubs(WorkflowServiceStubsOptions.newBuilder()
				.setTarget(address)
				.setMetricsScope(scope)
				.build());
	}

	@Bean
	WorkflowClient workflowClient(WorkflowServiceStubs temporalStubs, ObjectProvider<OpenTelemetry> telemetry) {
		WorkflowClientOptions.Builder options = WorkflowClientOptions.newBuilder();
		telemetry.ifAvailable(otel -> {
			GlobalTracer.registerIfAbsent(OpenTracingShim.createTracerShim(otel));
			options.setInterceptors(new OpenTracingClientInterceptor());
		});
		return WorkflowClient.newInstance(temporalStubs, options.build());
	}

	@Bean(destroyMethod = "shutdownNow")
	WorkerFactory temporalWorker(WorkflowClient workflowClient, OrderActivities activities,
			ObjectProvider<OpenTelemetry> telemetry) {
		WorkerFactoryOptions.Builder factoryOptions = WorkerFactoryOptions.newBuilder();
		telemetry.ifAvailable(otel -> {
			GlobalTracer.registerIfAbsent(OpenTracingShim.createTracerShim(otel));
			factoryOptions.setWorkerInterceptors(new OpenTracingWorkerInterceptor());
		});
		return startWorker(workflowClient, activities, factoryOptions, 5);
	}

	@Bean(destroyMethod = "shutdownNow")
	WorkerFactory temporalWorkerPeer(WorkflowClient workflowClient, OrderActivities activities,
			ObjectProvider<OpenTelemetry> telemetry) {
		WorkerFactoryOptions.Builder factoryOptions = WorkerFactoryOptions.newBuilder();
		telemetry.ifAvailable(otel -> {
			GlobalTracer.registerIfAbsent(OpenTracingShim.createTracerShim(otel));
			factoryOptions.setWorkerInterceptors(new OpenTracingWorkerInterceptor());
		});
		return startWorker(workflowClient, activities, factoryOptions, 5);
	}

	private static WorkerFactory startWorker(WorkflowClient workflowClient, OrderActivities activities,
			WorkerFactoryOptions.Builder factoryOptions, int slots) {
		WorkerFactory factory = WorkerFactory.newInstance(workflowClient, factoryOptions.build());
		// Two workers share Hikari's default pool of 10. Five slots each.
		Worker worker = factory.newWorker(TemporalDesk.QUEUE, WorkerOptions.newBuilder()
				.setMaxConcurrentActivityExecutionSize(slots)
				.build());
		worker.registerWorkflowImplementationTypes(OrderWorkflowImpl.class);
		worker.registerActivitiesImplementations(activities);
		factory.start();
		return factory;
	}

}
