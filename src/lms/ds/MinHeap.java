package lms.ds;

import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.function.Predicate;

/**
 * DSA TOPIC: HEAPS (priority queue)
 * A binary min-heap stored in an array. The smallest item (by the given
 * comparator) is always at index 0.
 *
 * Array layout: for the node at position index,
 *   parent = (index - 1) / 2, left child = 2 * index + 1, right child = 2 * index + 2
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
            Object[] largerArray = new Object[heap.length * 2];
            for (int index = 0; index < size; index++) largerArray[index] = heap[index];
            heap = largerArray;
        }
        heap[size] = item;
        if (position != null) position.put(item, size);
        siftUp(size);
        size++;
    }

    public T peek() {
        if (size == 0) throw new NoSuchElementException("Heap is empty");
        return itemAt(0);
    }

    /** Removes and returns the smallest item. */
    public T poll() {
        if (size == 0) throw new NoSuchElementException("Heap is empty");
        T smallest = itemAt(0);
        removeAt(0);
        return smallest;
    }

    /** Removes a specific item in O(log n). Returns false if it is not in the heap. */
    public boolean remove(T item) {
        if (position == null) throw new UnsupportedOperationException("heap is not indexed");
        Integer index = position.get(item);
        if (index == null) return false;
        removeAt(index);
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
        MinHeap<Integer> frontier = new MinHeap<>((firstIndex, secondIndex) -> comparator.compare(itemAt(firstIndex), itemAt(secondIndex)), false);
        frontier.insert(0);
        while (!frontier.isEmpty()) {
            int index = frontier.poll();
            T item = itemAt(index);
            if (!keepGoing.test(item)) break; // everything left is larger, so stop
            out.add(item);
            if (2 * index + 1 < size) frontier.insert(2 * index + 1);
            if (2 * index + 2 < size) frontier.insert(2 * index + 2);
        }
        return out;
    }

    /** Removes the item at index i: the last item fills the hole, then moves up or down. */
    private void removeAt(int index) {
        if (position != null) position.remove(itemAt(index));
        int last = size - 1;
        if (index != last) {
            heap[index] = heap[last];
            if (position != null) position.put(itemAt(index), index);
        }
        heap[last] = null;
        size--;
        if (index < size) {
            siftDown(index);
            siftUp(index);
        }
    }

    /**
     * Moves the item at index up until its parent is not larger. The item is held
     * aside and the larger parents slide down into the gap, so each step is
     * one move (and one position update) instead of a swap (two of each).
     */
    private void siftUp(int index) {
        T item = itemAt(index);
        while (index > 0) {
            int parent = (index - 1) / 2;
            if (comparator.compare(item, itemAt(parent)) >= 0) break;
            place(itemAt(parent), index);
            index = parent;
        }
        place(item, index);
    }

    /** Moves the item at index down until both children are not smaller (same gap technique). */
    private void siftDown(int index) {
        T item = itemAt(index);
        int firstLeafIndex = size / 2; // indexes below this have at least one child
        while (index < firstLeafIndex) {
            int child = 2 * index + 1;
            if (child + 1 < size && comparator.compare(itemAt(child + 1), itemAt(child)) < 0) child++;
            if (comparator.compare(itemAt(child), item) >= 0) break;
            place(itemAt(child), index);
            index = child;
        }
        place(item, index);
    }

    /** Stores item in slot index and records where it is. */
    private void place(T item, int index) {
        heap[index] = item;
        if (position != null) position.put(item, index);
    }

    @SuppressWarnings("unchecked")
    private T itemAt(int index) {
        return (T) heap[index];
    }
}
