package com.fgc.app.common;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/**
 * Per-shopper attempt budget. The Spring bean stores the window in Redis so
 * two shop processes share the 40 writes and 8 checkouts per minute. The
 * clock constructor keeps the window in this process for the unit test.
 */
@Component
public class ShopperAttempts {

	static final int CART_WRITES_PER_MINUTE = 40;

	static final int CHECKOUTS_PER_MINUTE = 8;

	private static final long WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();

	private static final int SWEEP_AT = 10_000;

	private static final DefaultRedisScript<Long> ADMIT = new DefaultRedisScript<>("""
			local now = tonumber(ARGV[1])
			local window = tonumber(ARGV[2])
			local limit = tonumber(ARGV[3])
			redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', now - window)
			if redis.call('ZCARD', KEYS[1]) >= limit then
			  return 0
			end
			redis.call('ZADD', KEYS[1], now, ARGV[4])
			redis.call('PEXPIRE', KEYS[1], window)
			return 1
			""", Long.class);

	private final ConcurrentHashMap<String, Window> attempts = new ConcurrentHashMap<>();

	private final StringRedisTemplate redis;

	private final Clock clock;

	private final int cartWrites;

	private final int checkouts;

	@Autowired
	public ShopperAttempts(StringRedisTemplate redis) {
		this(Clock.systemUTC(), CART_WRITES_PER_MINUTE, CHECKOUTS_PER_MINUTE, redis);
	}

	public ShopperAttempts(Clock clock, int cartWrites, int checkouts) {
		this(clock, cartWrites, checkouts, null);
	}

	private ShopperAttempts(Clock clock, int cartWrites, int checkouts, StringRedisTemplate redis) {
		this.clock = clock;
		this.cartWrites = cartWrites;
		this.checkouts = checkouts;
		this.redis = redis;
	}

	public void cartWrite(String email) {
		admit("cart:" + key(email), cartWrites);
	}

	public void checkout(String email) {
		admit("checkout:" + key(email), checkouts);
	}

	private void admit(String key, int limit) {
		long now = clock.millis();
		if (redis != null) {
			Long admitted = redis.execute(ADMIT, List.of("attempt:" + key), Long.toString(now),
					Long.toString(WINDOW_MILLIS), Integer.toString(limit), now + ":" + java.util.UUID.randomUUID());
			if (admitted == null || admitted == 0L) {
				throw new TooManyAttemptsException("Too many attempts. Wait a minute and try again.");
			}
			return;
		}
		if (attempts.size() > SWEEP_AT) {
			attempts.entrySet().removeIf(entry -> expired(entry.getValue(), now));
		}
		attempts.compute(key, (id, current) -> {
			List<Long> open = new ArrayList<>();
			if (current != null) {
				for (long stamp : current.stamps()) {
					if (now - stamp < WINDOW_MILLIS) {
						open.add(stamp);
					}
				}
			}
			if (open.size() >= limit) {
				throw new TooManyAttemptsException("Too many attempts. Wait a minute and try again.");
			}
			open.add(now);
			return new Window(List.copyOf(open));
		});
	}

	private static boolean expired(Window window, long now) {
		List<Long> stamps = window.stamps();
		return stamps.isEmpty() || now - stamps.get(stamps.size() - 1) >= WINDOW_MILLIS;
	}

	private static String key(String email) {
		if (email == null || email.isBlank()) {
			throw new IllegalArgumentException("Email is required");
		}
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private record Window(List<Long> stamps) {
	}

}
