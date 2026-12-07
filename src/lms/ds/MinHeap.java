package lms.ds;

import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.function.Predicate;

/**
 * DSA TOPIC: HEAPS (priority queue)
 * A binary min-heap stored in an array. The smallest item (by the given
 * comparator) is always at index 0.
 *
 * Array layout: for the node at index i,
 *   parent = (i - 1) / 2, left child = 2i + 1, right child = 2i + 2
 *
 * INDEXED heap: a hash table remembers where each item sits in the array,
 * so any item (not just the top) can be removed in O(log n). Without it,
 * removing from the middle would need an O(n) search for the item.
 *
 * Used for: tracking active loans by due date. The loan with the EARLIEST
 * due date is always on top, and a returned loan is removed immediately.
 *
 * Complexity:
 *   insert ......... O(log n)  (sift up)
 *   poll ........... O(log n)  (sift down)
 *   remove(item) ... O(log n)  (find position in O(1), then sift)
 *   peek ........... O(1)
 *   smallestWhile .. O(k log k) for the k smallest items (heap unchanged)
 */
public class MinHeap<T> {
    private Object[] heap = new Object[16];
    private int size;
    private final Comparator<T> comparator;
    private final HashTable<T, Integer> position; // item -> index in heap (null when not indexed)

    /** An indexed heap: supports remove(item) in O(log n). */
    public MinHeap(Comparator<T> comparator) {
        this(comparator, true);
    }

    /** indexed = false skips the position table (used for small throwaway helper heaps). */
    public MinHeap(Comparator<T> comparator, boolean indexed) {
        this.comparator = comparator;
        this.position = indexed ? new HashTable<>() : null;
    }

    public void insert(T item) {
        if (size == heap.length) {
            Object[] bigger = new Object[heap.length * 2];
            for (int i = 0; i < size; i++) bigger[i] = heap[i];
            heap = bigger;
        }
        heap[size] = item;
        if (position != null) position.put(item, size);
        siftUp(size);
        size++;
    }

    public T peek() {
        if (size == 0) throw new NoSuchElementException("Heap is empty");
        return at(0);
    }

    /** Removes and returns the smallest item. */
    public T poll() {
        if (size == 0) throw new NoSuchElementException("Heap is empty");
        T min = at(0);
        removeAt(0);
        return min;
    }

    /** Removes a specific item in O(log n). Returns false if it is not in the heap. */
    public boolean remove(T item) {
        if (position == null) throw new UnsupportedOperationException("heap is not indexed");
        Integer i = position.get(item);
        if (i == null) return false;
        removeAt(i);
        return true;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    /**
     * Returns the smallest items in ascending order, stopping at the first
     * item for which keepGoing is false. The heap itself is NOT changed.
     *
     * How: a small helper heap holds array positions ("frontier"). We start
     * with the root. Each step takes the smallest position, outputs it, and
     * adds its two children. A child is never smaller than its parent, so
     * this visits items in sorted order, touching only what it outputs.
     *
     * Complexity: O(k log k) for k items returned.
     */
    public DynamicArray<T> smallestWhile(Predicate<T> keepGoing) {
        DynamicArray<T> out = new DynamicArray<>();
        if (size == 0) return out;
        MinHeap<Integer> frontier = new MinHeap<>((a, b) -> comparator.compare(at(a), at(b)), false);
        frontier.insert(0);
        while (!frontier.isEmpty()) {
            int i = frontier.poll();
            T item = at(i);
            if (!keepGoing.test(item)) break; // everything left is larger, so stop
            out.add(item);
            if (2 * i + 1 < size) frontier.insert(2 * i + 1);
            if (2 * i + 2 < size) frontier.insert(2 * i + 2);
        }
        return out;
    }

    /** Removes the item at index i: the last item fills the hole, then moves up or down. */
    private void removeAt(int i) {
        if (position != null) position.remove(at(i));
        int last = size - 1;
        if (i != last) {
            heap[i] = heap[last];
            if (position != null) position.put(at(i), i);
        }
        heap[last] = null;
        size--;
        if (i < size) {
            siftDown(i);
            siftUp(i);
        }
    }

    /** Moves the item at i up while it is smaller than its parent. */
    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (comparator.compare(at(i), at(parent)) >= 0) break;
            swap(i, parent);
            i = parent;
        }
    }

    /** Moves the item at i down while a child is smaller than it. */
    private void siftDown(int i) {
        while (true) {
            int left = 2 * i + 1;
            int right = 2 * i + 2;
            int smallest = i;
            if (left < size && comparator.compare(at(left), at(smallest)) < 0) smallest = left;
            if (right < size && comparator.compare(at(right), at(smallest)) < 0) smallest = right;
            if (smallest == i) break;
            swap(i, smallest);
            i = smallest;
        }
    }

    @SuppressWarnings("unchecked")
    private T at(int i) {
        return (T) heap[i];
    }

    private void swap(int a, int b) {
        Object tmp = heap[a];
        heap[a] = heap[b];
        heap[b] = tmp;
        if (position != null) {
            position.put(at(a), a);
            position.put(at(b), b);
        }
    }
}
