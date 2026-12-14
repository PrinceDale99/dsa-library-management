package lms.ds;

import java.util.Comparator;

/**
 * DSA TOPICS: SORTING + RECURSION
 * Merge sort (divide and conquer).
 *
 * Used for: sorting the catalog by author, year, category or availability,
 * sorting borrowers by name, and ordering the transaction log after loading.
 *
 * Why merge sort?
 *  - Guaranteed O(n log n) in every case (quick sort can hit O(n^2)).
 *  - It is STABLE: items that compare equal keep their earlier order. This
 *    lets us sort by category and keep titles in order inside each category.
 *
 * Complexity: time O(n log n), extra space O(n). Two cheap shortcuts: two halves
 * that are already in order are not merged, and a merge copies only its left half.
 */
public final class MergeSort {

    private MergeSort() {
    }

    /** Returns a NEW sorted array; the input is not changed. */
    public static <T> DynamicArray<T> sort(DynamicArray<T> input, Comparator<T> comparator) {
        int itemCount = input.size();
        Object[] items = new Object[itemCount];
        for (int i = 0; i < itemCount; i++) items[i] = input.get(i);
        Object[] leftHalfCopy = new Object[itemCount];
        mergeSort(items, leftHalfCopy, 0, itemCount - 1, comparator);

        DynamicArray<T> sorted = new DynamicArray<>(Math.max(1, itemCount));
        for (Object element : items) {
            @SuppressWarnings("unchecked")
            T item = (T) element;
            sorted.add(item);
        }
        return sorted;
    }

    /** Recursively sorts items[low..high]. */
    @SuppressWarnings("unchecked")
    private static <T> void mergeSort(Object[] items, Object[] leftHalfCopy, int low, int high, Comparator<T> comparator) {
        if (low >= high) return;                 // base case: 0 or 1 element is already sorted
        int middle = low + (high - low) / 2;
        mergeSort(items, leftHalfCopy, low, middle, comparator);     // sort left half
        mergeSort(items, leftHalfCopy, middle + 1, high, comparator); // sort right half
        // Already in order (common: the input often comes pre-sorted by title)? Then nothing to merge.
        if (comparator.compare((T) items[middle], (T) items[middle + 1]) <= 0) return;
        merge(items, leftHalfCopy, low, middle, high, comparator);     // combine the two sorted halves
    }

    /**
     * Merges items[low..middle] and items[middle+1..high]. Only the left half is copied aside:
     * the right half is already in place and is never overwritten before it is
     * read, so half as much copying as copying the whole range.
     */
    @SuppressWarnings("unchecked")
    private static <T> void merge(Object[] items, Object[] leftHalfCopy, int low, int middle, int high, Comparator<T> comparator) {
        for (int position = low; position <= middle; position++) leftHalfCopy[position] = items[position];
        int leftIndex = low;          // next unused item of the left half (the copy)
        int rightIndex = middle + 1;  // next unused item of the right half
        int outputIndex = low;        // next slot to fill
        while (leftIndex <= middle && rightIndex <= high) {
            if (comparator.compare((T) items[rightIndex], (T) leftHalfCopy[leftIndex]) < 0) {
                items[outputIndex++] = items[rightIndex++];
            } else {
                items[outputIndex++] = leftHalfCopy[leftIndex++]; // equal items: the left one goes first -> stable
            }
        }
        while (leftIndex <= middle) items[outputIndex++] = leftHalfCopy[leftIndex++]; // leftovers of the left half (the right half is already in place)
    }
}
