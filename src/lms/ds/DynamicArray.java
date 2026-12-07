package lms.ds;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * DSA TOPIC: ARRAYS
 * A resizable array (our own version of ArrayList).
 *
 * Used for: the main book catalog, the chronological transaction log,
 * and as a general-purpose list returned by searches.
 *
 * Why an array? Index access is O(1), and arrays are what merge sort and
 * binary search work on.
 *
 * Complexity:
 *   get / set ............ O(1)
 *   add (at end) ......... O(1) amortized (doubles capacity when full)
 *   removeAt ............. O(n) (elements after i shift left)
 *   removeLast ........... O(1)
 */
public class DynamicArray<T> implements Iterable<T> {
    private Object[] data;
    private int size;

    public DynamicArray() {
        this(8);
    }

    public DynamicArray(int initialCapacity) {
        data = new Object[Math.max(1, initialCapacity)];
    }

    /** Appends an element to the end. Doubles the array when it is full. */
    public void add(T item) {
        if (size == data.length) {
            grow();
        }
        data[size++] = item;
    }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        checkIndex(index);
        return (T) data[index];
    }

    public void set(int index, T item) {
        checkIndex(index);
        data[index] = item;
    }

    /** Removes the element at index and shifts the rest left. */
    public T removeAt(int index) {
        checkIndex(index);
        T removed = get(index);
        for (int i = index; i < size - 1; i++) {
            data[i] = data[i + 1];
        }
        data[--size] = null;
        return removed;
    }

    /** Removes every element. */
    public void clear() {
        for (int i = 0; i < size; i++) data[i] = null;
        size = 0;
    }

    /** Removes and returns the last element in O(1) (nothing has to shift). */
    public T removeLast() {
        return removeAt(size - 1);
    }

    /** Removes the first element equal to item. Returns true if found. */
    public boolean remove(T item) {
        for (int i = 0; i < size; i++) {
            if (data[i] == null ? item == null : data[i].equals(item)) {
                removeAt(i);
                return true;
            }
        }
        return false;
    }

    public boolean contains(T item) {
        for (int i = 0; i < size; i++) {
            if (data[i] == null ? item == null : data[i].equals(item)) {
                return true;
            }
        }
        return false;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** Returns a shallow copy (same elements, new array). */
    public DynamicArray<T> copy() {
        DynamicArray<T> c = new DynamicArray<>(Math.max(1, size));
        for (int i = 0; i < size; i++) {
            c.add(get(i));
        }
        return c;
    }

    private void grow() {
        Object[] bigger = new Object[data.length * 2];
        for (int i = 0; i < size; i++) {
            bigger[i] = data[i];
        }
        data = bigger;
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index " + index + ", size " + size);
        }
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private int i = 0;

            public boolean hasNext() {
                return i < size;
            }

            public T next() {
                if (!hasNext()) throw new NoSuchElementException();
                return get(i++);
            }
        };
    }
}
