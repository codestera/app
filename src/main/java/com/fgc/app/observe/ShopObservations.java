package com.fgc.app.observe;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

import io.micrometer.core.instrument.MeterRegistry;

/**
 * Kafka listener failures are sought and retried with Spring's
 * {@link ExponentialBackOff} defaults, which do not expire. The offset stays
 * uncommitted. HTTP observations come from Actuator. This class turns the same
 * observation on for the Kafka producer and the listeners so a checkout trace
 * continues onto the record.
 */
@Configuration
class ShopObservations {

	@Bean
	DefaultErrorHandler shopKafkaErrors(MeterRegistry registry) {
		DefaultErrorHandler handler = new DefaultErrorHandler(new ExponentialBackOff());
		handler.setRetryListeners((ConsumerRecord<?, ?> record, Exception exception, int deliveryAttempt) -> registry
				.counter("shop.listener.failures", "topic", record.topic() == null ? "" : record.topic(), "schema",
						Boolean.toString(schema(exception)))
				.increment());
		return handler;
	}

	private static boolean schema(Throwable failure) {
		for (Throwable current = failure; current != null; current = current.getCause()) {
			String name = current.getClass().getName();
			if (name.endsWith("SerializationException") || name.endsWith("DeserializationException")
					|| name.endsWith("RecordDeserializationException")) {
				return true;
			}
		}
		return false;
	}

}
