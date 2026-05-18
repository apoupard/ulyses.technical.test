package com.septeo.ulyses.technical.test.sort;

import java.util.Comparator;

/**
 * Fixed-topK min-heap used to compute the top-K largest counts in a single
 * pass. The README forbids SQL-level sorting, Collections.sort() and any
 * built-in sort utility, and asks for an implementation that scales to
 * millions of records, so the selection runs in O(N log K) time and O(K) space.
 *
 * <p>Each slot holds an {@link Entry} pairing an item reference of type
 * {@code T} with its count. The caller supplies an optional
 * {@link Comparator} used solely to break ties when counts are equal.
 *
 * @param <T> the item type held alongside each count
 */
public final class TopKMinHeap<T> {

    private final int topK;
    private final Entry<T>[] items;
    private final Comparator<? super T> tiebreak;
    private int size;

    /**
     * Build a min-heap retaining at most {@code topK} entries.
     *
     * @param topK the maximum number of entries to keep
     * @param tiebreak comparator applied only when two counts are equal; may
     *                 be {@code null}, in which case ties resolve as
     *                 first-seen-survives
     */
    @SuppressWarnings("unchecked")
    public TopKMinHeap(int topK, Comparator<? super T> tiebreak) {
        if (topK <= 0) {
            throw new IllegalArgumentException("topK must be positive");
        }
        this.topK = topK;
        this.items = (Entry<T>[]) new Entry[topK];
        this.tiebreak = tiebreak;
        this.size = 0;
    }

    /**
     * Get the current heap size.
     *
     * @return the number of entries currently in the heap
     */
    public int size() {
        return size;
    }

    /**
     * Offer a candidate. If the heap is not full it is inserted; otherwise the
     * candidate replaces the root iff it is strictly greater than the root.
     *
     * @param item  the candidate item
     * @param count the candidate count
     */
    public void offer(T item, long count) {
        if (size < topK) {
            items[size] = new Entry<>(item, count);
            siftUp(size);
            size++;
        } else if (compare(count, item, items[0]) > 0) {
            items[0] = new Entry<>(item, count);
            siftDown(0);
        }
    }

    /**
     * Remove and return the smallest entry.
     *
     * @return the smallest entry, or {@code null} if the heap is empty
     */
    public Entry<T> pollMin() {
        if (size == 0) {
            return null;
        }
        Entry<T> min = items[0];
        size--;
        if (size > 0) {
            items[0] = items[size];
            items[size] = null;
            siftDown(0);
        } else {
            items[0] = null;
        }
        return min;
    }

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) >>> 1;
            if (compare(items[i], items[parent]) < 0) {
                swap(i, parent);
                i = parent;
            } else {
                break;
            }
        }
    }

    private void siftDown(int i) {
        while (true) {
            int left = (i << 1) + 1;
            int right = left + 1;
            int smallest = i;
            if (left < size && compare(items[left], items[smallest]) < 0) {
                smallest = left;
            }
            if (right < size && compare(items[right], items[smallest]) < 0) {
                smallest = right;
            }
            if (smallest == i) {
                return;
            }
            swap(i, smallest);
            i = smallest;
        }
    }

    private void swap(int a, int b) {
        Entry<T> tmp = items[a];
        items[a] = items[b];
        items[b] = tmp;
    }

    private int compare(Entry<T> a, Entry<T> b) {
        return compare(a.count(), a.item(), b);
    }

    private int compare(long countA, T itemA, Entry<T> b) {
        int c = Long.compare(countA, b.count());
        if (c != 0) return c;
        if (tiebreak == null) return 0;
        return tiebreak.compare(itemA, b.item());
    }

    /**
     * A heap entry pairing an item with its count.
     *
     * @param <T> the item type
     */
    public record Entry<T>(T item, long count) {}
}
