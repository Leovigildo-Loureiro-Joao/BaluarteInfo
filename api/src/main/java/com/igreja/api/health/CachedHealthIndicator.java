package com.igreja.api.health;

import java.time.Duration;
import java.util.function.Supplier;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

abstract class CachedHealthIndicator implements HealthIndicator {

    private static final long CACHE_NANOS = Duration.ofSeconds(30).toNanos();
    private volatile Health cachedHealth;
    private volatile long lastCheckNanos;

    @Override
    public final Health health() {
        long now = System.nanoTime();
        Health result = cachedHealth;
        if (result != null && now - lastCheckNanos < CACHE_NANOS) {
            return result;
        }
        synchronized (this) {
            now = System.nanoTime();
            if (cachedHealth == null || now - lastCheckNanos >= CACHE_NANOS) {
                cachedHealth = checkHealth();
                lastCheckNanos = System.nanoTime();
            }
            return cachedHealth;
        }
    }

    protected abstract Health checkHealth();

    protected Health check(String service, Supplier<?> operation) {
        try {
            operation.get();
            return Health.up().withDetail("service", service).withDetail("available", true).build();
        } catch (Exception exception) {
            return Health.down().withDetail("service", service)
                    .withDetail("available", false)
                    .withDetail("reason", exception.getClass().getSimpleName())
                    .build();
        }
    }
}
