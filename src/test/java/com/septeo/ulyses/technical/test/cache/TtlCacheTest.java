package com.septeo.ulyses.technical.test.cache;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link TtlCache}.
 *
 * <p>Covers the README requirements: cached entries are returned until they
 * expire, the supplier is called on miss and refresh, manual invalidation
 * forces a reload, and concurrent misses on the same key invoke the supplier
 * exactly once.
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
        TtlCache<String, Integer> cache = new TtlCache<>(Duration.ofSeconds(10), clock);
        AtomicInteger calls = new AtomicInteger();

        assertEquals(1, cache.get("k", calls::incrementAndGet));
        assertEquals(1, cache.get("k", calls::incrementAndGet));
        clock.advance(Duration.ofSeconds(9));
        assertEquals(1, cache.get("k", calls::incrementAndGet));
        assertEquals(1, calls.get());
    }

    @Test
    void reloadsAfterExpiry() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        TtlCache<String, Integer> cache = new TtlCache<>(Duration.ofSeconds(10), clock);
        AtomicInteger calls = new AtomicInteger();

        cache.get("k", calls::incrementAndGet);
        clock.advance(Duration.ofSeconds(11));
        assertEquals(2, cache.get("k", calls::incrementAndGet));
        assertEquals(2, calls.get());
    }

    @Test
    void invalidateForcesReload() {
        TtlCache<String, Integer> cache = new TtlCache<>(Duration.ofMinutes(5));
        AtomicInteger calls = new AtomicInteger();

        cache.get("k", calls::incrementAndGet);
        cache.invalidate("k");
        cache.get("k", calls::incrementAndGet);
        assertEquals(2, calls.get());
    }

    @Test
    void concurrentMissesInvokeLoaderOnce() throws Exception {
        TtlCache<String, Integer> cache = new TtlCache<>(Duration.ofMinutes(5));
        AtomicInteger calls = new AtomicInteger();
        int threads = 32;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        ExecutorService pool = Executors.newFixedThreadPool(threads);

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    cache.get("k", () -> {
                        try { Thread.sleep(20); } catch (InterruptedException ignored) {}
                        return calls.incrementAndGet();
                    });
                } catch (InterruptedException ignored) {
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertTrue(done.await(5, TimeUnit.SECONDS));
        pool.shutdownNow();

        assertEquals(1, calls.get(), "loader must run exactly once for a shared missing key");
    }
}
