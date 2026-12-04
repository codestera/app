package com.fgc.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.fgc.app.common.ShopperAttempts;
import com.fgc.app.common.TooManyAttemptsException;

class ShopperAttemptsTest {

	@Test
	void cartWritesShareAMinuteAndAFoldedEmail() {
		ManualClock clock = new ManualClock(Instant.parse("2026-09-30T16:00:00Z"));
		ShopperAttempts attempts = new ShopperAttempts(clock, 2, 1);

		attempts.cartWrite("Ada@Example.com");
		attempts.cartWrite("ada@example.com");

		assertThrows(TooManyAttemptsException.class, () -> attempts.cartWrite("ada@example.com"));
		clock.advance(Duration.ofMinutes(1));
		attempts.cartWrite("ada@example.com");
	}

	@Test
	void checkoutBudgetIsSeparateFromCartWrites() {
		ManualClock clock = new ManualClock(Instant.parse("2026-09-30T16:00:00Z"));
		ShopperAttempts attempts = new ShopperAttempts(clock, 2, 1);

		attempts.cartWrite("ada@example.com");
		attempts.checkout("ada@example.com");

		assertThrows(TooManyAttemptsException.class, () -> attempts.checkout("ada@example.com"));
		attempts.cartWrite("ada@example.com");
	}

	@Test
	void onePermitAdmitsASingleCaller() throws Exception {
		ShopperAttempts attempts = new ShopperAttempts(Clock.systemUTC(), 1, 1);
		ExecutorService pool = Executors.newFixedThreadPool(2);
		CountDownLatch start = new CountDownLatch(1);
		AtomicInteger allowed = new AtomicInteger();
		AtomicInteger rejected = new AtomicInteger();
		Runnable attempt = () -> {
			try {
				start.await();
				try {
					attempts.cartWrite("ada@example.com");
					allowed.incrementAndGet();
				}
				catch (TooManyAttemptsException exception) {
					rejected.incrementAndGet();
				}
			}
			catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
		};
		Future<?> first = pool.submit(attempt);
		Future<?> second = pool.submit(attempt);
		start.countDown();
		first.get();
		second.get();
		pool.shutdown();

		assertEquals(1, allowed.get());
		assertEquals(1, rejected.get());
	}

	private static final class ManualClock extends Clock {

		private Instant instant;

		private ManualClock(Instant instant) {
			this.instant = instant;
		}

		private void advance(Duration duration) {
			instant = instant.plus(duration);
		}

		@Override
		public Instant instant() {
			return instant;
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

	}

}
