package com.knoxa.backend.infra.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CaffeineRateLimiter implements RateLimiter {

	private final RateLimitProperties properties;
	private final ConcurrentHashMap<String, Cache<String, AtomicInteger>> buckets =
			new ConcurrentHashMap<>();

	@Override
	public boolean tryAcquire(RateLimitPolicy policy, String key) {
		Cache<String, AtomicInteger> cache = buckets.computeIfAbsent(policy.name(), name -> newBucket(policy));
		AtomicInteger counter = cache.get(key, k -> new AtomicInteger());
		int maxAttempts = policy.maxAttempts();
		int previous = counter.getAndUpdate(current -> current >= maxAttempts ? current : current + 1);
		return previous < maxAttempts;
	}

	@Override
	public void reset(RateLimitPolicy policy, String key) {
		Cache<String, AtomicInteger> cache = buckets.get(policy.name());
		if (cache != null) {
			cache.invalidate(key);
		}
	}

	private Cache<String, AtomicInteger> newBucket(RateLimitPolicy policy) {
		return Caffeine.newBuilder()
				.expireAfterWrite(policy.window())
				.maximumSize(properties.maxEntriesPerBucket())
				.build();
	}
}
