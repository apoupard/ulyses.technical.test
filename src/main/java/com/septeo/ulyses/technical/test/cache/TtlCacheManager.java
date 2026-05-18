package com.septeo.ulyses.technical.test.cache;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.lang.NonNull;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Spring {@link CacheManager} backed by our own {@link TtlCache}.
 */
public class TtlCacheManager implements CacheManager {

    private final Duration ttl;
    private final ConcurrentHashMap<String, Cache> caches = new ConcurrentHashMap<>();

    /**
     * Build a cache manager whose caches all share the given TTL.
     *
     * @param ttl the time-to-live applied to every entry of every cache
     */
    public TtlCacheManager(Duration ttl) {
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("ttl must be positive");
        }
        this.ttl = ttl;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Cache getCache(@NonNull String name) {
        return caches.computeIfAbsent(name, key -> new TtlCache<Object, Object>(key, ttl));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @NonNull
    public Collection<String> getCacheNames() {
        return Collections.unmodifiableSet(caches.keySet());
    }
}
