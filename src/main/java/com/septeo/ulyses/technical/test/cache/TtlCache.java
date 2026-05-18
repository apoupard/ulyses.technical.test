package com.septeo.ulyses.technical.test.cache;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Thread-safe cache with a fixed per-entry TTL.
 *
 * <p>Implements the README requirements: check whether the entry exists and
 * has not expired, otherwise call the supplier and update the cache, while
 * handling concurrency so a single loader runs per key per miss.
 */
public class TtlCache<K, V> {

    private final ConcurrentHashMap<K, Entry<V>> entries = new ConcurrentHashMap<>();
    private final long ttlMillis;
    private final Clock clock;

    /**
     * Build a cache with the given TTL.
     *
     * @param ttl the time-to-live applied to every entry
     */
    public TtlCache(Duration ttl) {
        this(ttl, Clock.systemUTC());
    }

    /**
     * Build a cache with the given TTL and clock (test seam).
     *
     * @param ttl   the time-to-live applied to every entry
     * @param clock the clock used to evaluate expiry
     */
    public TtlCache(Duration ttl, Clock clock) {
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("ttl must be positive");
        }
        this.ttlMillis = ttl.toMillis();
        this.clock = clock;
    }

    /**
     * Return the value for the key, calling the supplier when the cache has
     * no fresh entry and storing the result.
     *
     * @param key    the cache key
     * @param loader the supplier invoked on a miss
     * @return the cached or freshly loaded value
     */
    public V get(K key, Supplier<V> loader) {
        long now = clock.millis();
        Entry<V> cached = entries.get(key);
        if (cached != null && cached.expiresAt > now) {
            return cached.value;
        }
        Entry<V> result = entries.compute(key, (k, existing) -> {
            long t = clock.millis();
            if (existing != null && existing.expiresAt > t) {
                return existing;
            }
            return new Entry<>(loader.get(), t + ttlMillis);
        });
        return result.value;
    }

    /**
     * Remove a single key from the cache.
     *
     * @param key the cache key to invalidate
     */
    public void invalidate(K key) {
        entries.remove(key);
    }

    /**
     * Drop every entry from the cache.
     */
    public void invalidateAll() {
        entries.clear();
    }

    int size() {
        return entries.size();
    }

    private record Entry<V>(V value, long expiresAt) {}
}
