package com.knoxa.backend.infra.ratelimit;

public interface RateLimiter {

	boolean tryAcquire(RateLimitPolicy policy, String key);

	void reset(RateLimitPolicy policy, String key);
}
