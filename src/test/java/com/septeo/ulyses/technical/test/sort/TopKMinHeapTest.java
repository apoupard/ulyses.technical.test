package com.septeo.ulyses.technical.test.sort;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pure unit tests for {@link TopKMinHeap}.
 *
 * The README forbids {@link java.util.Collections#sort} and any built-in
 * sort utility, so the production code is verified independently by an
 * oracle that brute-forces the expected top-K (sort + take-K is fine in
 * test code).
 */
class TopKMinHeapTest {

    @Test
    void rejectsNonPositiveCapacity() {
        assertThatThrownBy(() -> new TopKMinHeap<Long>(0, Comparator.naturalOrder()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TopKMinHeap<Long>(-1, Comparator.naturalOrder()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void emptyHeapHasSizeZero() {
        TopKMinHeap<Long> heap = new TopKMinHeap<>(5, Comparator.naturalOrder());
        assertThat(heap.size()).isZero();
        assertThat(heap.pollMin()).isNull();
    }

    @Test
    void retainsAllWhenInputSmallerThanCapacity() {
        TopKMinHeap<Long> heap = new TopKMinHeap<>(5, Comparator.naturalOrder());
        heap.offer(1L, 10L);
        heap.offer(2L, 20L);

        assertThat(heap.size()).isEqualTo(2);
        TopKMinHeap.Entry<Long> a = heap.pollMin();
        TopKMinHeap.Entry<Long> b = heap.pollMin();
        assertThat(a.count()).isEqualTo(10L);
        assertThat(b.count()).isEqualTo(20L);
    }

    @Test
    void keepsTopFiveWhenInputExceedsCapacity() {
        TopKMinHeap<Long> heap = new TopKMinHeap<>(5, Comparator.naturalOrder());
        // counts: 1..10 in arbitrary order, top 5 should be 6,7,8,9,10
        long[] order = {3, 7, 1, 9, 4, 10, 2, 6, 8, 5};
        for (long c : order) {
            heap.offer(c, c);
        }
        assertThat(heap.size()).isEqualTo(5);
        assertThat(drainAscending(heap)).containsExactly(6L, 7L, 8L, 9L, 10L);
    }

    @Test
    void pollMinDrainsInAscendingOrder() {
        TopKMinHeap<Long> heap = new TopKMinHeap<>(4, Comparator.naturalOrder());
        heap.offer(1L, 50L);
        heap.offer(2L, 10L);
        heap.offer(3L, 30L);
        heap.offer(4L, 20L);

        assertThat(drainAscending(heap)).containsExactly(10L, 20L, 30L, 50L);
    }

    @Test
    void tiesBreakBySmallerIdFirst() {
        // All four entries share count=5; capacity=2 so only the two with the
        // *larger* ids survive (smaller-id is treated as smaller by the heap).
        TopKMinHeap<Long> heap = new TopKMinHeap<>(2, Comparator.naturalOrder());
        heap.offer(1L, 5L);
        heap.offer(2L, 5L);
        heap.offer(3L, 5L);
        heap.offer(4L, 5L);

        TopKMinHeap.Entry<Long> min = heap.pollMin();
        TopKMinHeap.Entry<Long> max = heap.pollMin();
        assertThat(min.item()).isEqualTo(3L);
        assertThat(max.item()).isEqualTo(4L);
    }

    @Test
    void matchesBruteForceOracleOnLargeRandomInput() {
        final int n = 50_000;
        final int k = 5;
        Random rng = new Random(42);

        TopKMinHeap<Long> heap = new TopKMinHeap<>(k, Comparator.naturalOrder());
        List<Long> all = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            long count = rng.nextInt(1_000_000);
            heap.offer((long) i, count);
            all.add(count);
        }

        // Oracle: sort descending, take K. Test code is allowed to use
        // Collections.sort - only the production code is constrained.
        Collections.sort(all, Collections.reverseOrder());
        List<Long> expected = all.subList(0, k);

        List<Long> actual = drainDescending(heap);
        assertThat(actual).containsExactlyElementsOf(expected);
    }

    private static List<Long> drainAscending(TopKMinHeap<Long> heap) {
        List<Long> out = new ArrayList<>(heap.size());
        TopKMinHeap.Entry<Long> e;
        while ((e = heap.pollMin()) != null) {
            out.add(e.count());
        }
        return out;
    }

    private static List<Long> drainDescending(TopKMinHeap<Long> heap) {
        List<Long> ascending = drainAscending(heap);
        List<Long> descending = new ArrayList<>(ascending.size());
        for (int i = ascending.size() - 1; i >= 0; i--) {
            descending.add(ascending.get(i));
        }
        return descending;
    }
}
