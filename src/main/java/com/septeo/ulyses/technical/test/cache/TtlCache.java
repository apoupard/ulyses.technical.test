package com.septeo.ulyses.technical.test.cache;

import org.springframework.cache.Cache;
import org.springframework.cache.support.SimpleValueWrapper;
import org.springframework.lang.NonNull;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe cache with a fixed per-entry TTL that directly implements
 * Spring's {@link Cache} contract.
 *
 * <p>Implements the README requirements: check whether the entry exists and
 * has not expired, otherwise call the supplier and update the cache, while
 * handling concurrency so a single loader runs per key per miss.
 */
public class TtlCache<K, V> implements Cache {

    private final String name;
    private final ConcurrentHashMap<K, Entry<V>> entries = new ConcurrentHashMap<>();
    private final long ttlMillis;
    private final Clock clock;

    /**
     * Build a cache with the given name and TTL.
     *
     * @param name the cache name
     * @param ttl  the time-to-live applied to every entry
     */
    public TtlCache(String name, Duration ttl) {
        this(name, ttl, Clock.systemUTC());
    }

    /**
     * Build a cache with the given name, TTL and clock (test seam).
     *
     * @param name  the cache name
     * @param ttl   the time-to-live applied to every entry
     * @param clock the clock used to evaluate expiry
     */
    public TtlCache(String name, Duration ttl, Clock clock) {
        if (name == null) {
            throw new IllegalArgumentException("name must not be null");
        }
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("ttl must be positive");
        }
        this.name = name;
        this.ttlMillis = ttl.toMillis();
        this.clock = clock;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @NonNull
    public String getName() {
        return name;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @NonNull
    public Object getNativeCache() {
        return entries;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ValueWrapper get(@NonNull Object key) {
        Entry<V> cached = entries.get(key);
        if (cached == null || cached.expiresAt() <= clock.millis()) {
            return null;
        }
        return new SimpleValueWrapper(cached.value());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(@NonNull Object key, Class<T> type) {
        ValueWrapper wrapper = get(key);
        if (wrapper == null) {
            return null;
        }
        Object value = wrapper.get();
        if (value != null && type != null && !type.isInstance(value)) {
            throw new IllegalStateException(
                    "Cached value is not of required type [" + type.getName() + "]: " + value);
        }
        return (T) value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(@NonNull Object key, @NonNull Callable<T> valueLoader) {
        Entry<V> result = entries.compute((K) key, (k, existing) -> {
            long now = clock.millis();
            if (existing != null && existing.expiresAt() > now) {
                return existing;
            }
            try {
                V value = (V) valueLoader.call();
                return new Entry<>(value, now + ttlMillis);
            } catch (Exception e) {
                throw new ValueRetrievalException(key, valueLoader, e);
            }
        });
        return (T) result.value();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public void put(@NonNull Object key, Object value) {
        entries.put((K) key, new Entry<>((V) value, clock.millis() + ttlMillis));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void evict(@NonNull Object key) {
        entries.remove(key);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void clear() {
        entries.clear();
    }

    private record Entry<V>(V value, long expiresAt) {}
}
