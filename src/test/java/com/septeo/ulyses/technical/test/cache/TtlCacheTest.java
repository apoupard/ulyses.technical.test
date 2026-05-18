package com.septeo.ulyses.technical.test.cache;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link TtlCache}.
 *
 * <p>Covers the README requirements: cached entries are returned until they
 * expire, the supplier is called on miss and refresh, manual invalidation
 * forces a reload, and concurrent misses on the same key invoke the supplier
 * exactly once. Also exercises the Spring {@link Cache} surface implemented
 * directly on {@link TtlCache}.
 */
class TtlCacheTest {

    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant instant) { this.instant = instant; }
        void advance(Duration d) { instant = instant.plus(d); }
        @Override public ZoneId getZone() { return ZoneId.systemDefault(); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instant; }
    }

    @Test
    void returnsCachedValueUntilExpiry() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        TtlCache<String, Integer> cache = new TtlCache<>("test", Duration.ofSeconds(10), clock);
        AtomicInteger calls = new AtomicInteger();

        assertThat(cache.get("k", calls::incrementAndGet)).isEqualTo(1);
        assertThat(cache.get("k", calls::incrementAndGet)).isEqualTo(1);
        clock.advance(Duration.ofSeconds(9));
        assertThat(cache.get("k", calls::incrementAndGet)).isEqualTo(1);
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void reloadsAfterExpiry() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        TtlCache<String, Integer> cache = new TtlCache<>("test", Duration.ofSeconds(10), clock);
        AtomicInteger calls = new AtomicInteger();

        cache.get("k", calls::incrementAndGet);
        clock.advance(Duration.ofSeconds(11));
        assertThat(cache.get("k", calls::incrementAndGet)).isEqualTo(2);
        assertThat(calls.get()).isEqualTo(2);
    }

    @Test
    void evictForcesReload() {
        TtlCache<String, Integer> cache = new TtlCache<>("test", Duration.ofMinutes(5));
        AtomicInteger calls = new AtomicInteger();

        cache.get("k", calls::incrementAndGet);
        cache.evict("k");
        cache.get("k", calls::incrementAndGet);
        assertThat(calls.get()).isEqualTo(2);
    }

    @Test
    void concurrentMissesInvokeLoaderOnce() throws Exception {
        TtlCache<String, Integer> cache = new TtlCache<>("test", Duration.ofMinutes(5));
        AtomicInteger calls = new AtomicInteger();
        int threads = 32;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {

            for (int i = 0; i < threads; i++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        cache.get("k", () -> {
                            try {
                                Thread.sleep(20);
                            } catch (InterruptedException ignored) {
                            }
                            return calls.incrementAndGet();
                        });
                    } catch (InterruptedException ignored) {
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertThat(done.await(5, TimeUnit.SECONDS)).isTrue();
            pool.shutdownNow();
        }

        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void getReturnsNullOnMiss() {
        TtlCache<String, String> cache = new TtlCache<>("test", Duration.ofMinutes(5));
        assertThat(cache.get("missing")).isNull();
    }

    @Test
    void getReturnsWrappedValueOnHit() {
        TtlCache<String, String> cache = new TtlCache<>("test", Duration.ofMinutes(5));
        cache.put("k", "v");
        assertThat(cache.get("k")).isNotNull();
        assertThat(cache.get("k").get()).isEqualTo("v");
    }

    @Test
    void typedGetReturnsCastValue() {
        TtlCache<String, String> cache = new TtlCache<>("test", Duration.ofMinutes(5));
        cache.put("k", "v");
        assertThat(cache.get("k", String.class)).isEqualTo("v");
    }

    @Test
    void typedGetRejectsMismatchedType() {
        TtlCache<String, String> cache = new TtlCache<>("test", Duration.ofMinutes(5));
        cache.put("k", "v");
        assertThatThrownBy(() -> cache.get("k", Integer.class))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void getWithLoaderWrapsCheckedExceptions() {
        TtlCache<String, String> cache = new TtlCache<>("test", Duration.ofMinutes(5));
        assertThatThrownBy(() -> cache.get("k", () -> {
            throw new IllegalAccessException("boom");
        })).isInstanceOf(Cache.ValueRetrievalException.class);
    }

    @Test
    void clearRemovesEverything() {
        TtlCache<String, Integer> cache = new TtlCache<>("test", Duration.ofMinutes(5));
        cache.put("a", 1);
        cache.put("b", 2);
        cache.clear();
        assertThat(cache.get("a")).isNull();
        assertThat(cache.get("b")).isNull();
    }

    @Test
    void exposesNameAndNativeCache() {
        TtlCache<String, String> cache = new TtlCache<>("named", Duration.ofMinutes(5));
        assertThat(cache.getName()).isEqualTo("named");
        assertThat(cache.getNativeCache()).isNotNull();
    }

    @Test
    void rejectsInvalidConstructorArgs() {
        assertThatThrownBy(() -> new TtlCache<>(null, Duration.ofMinutes(5)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TtlCache<>("x", Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TtlCache<>("x", Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
