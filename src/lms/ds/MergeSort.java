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
    public static <T> DynamicArray<T> sort(DynamicArray<T> input, Comparator<T> cmp) {
        int n = input.size();
        Object[] a = new Object[n];
        for (int i = 0; i < n; i++) a[i] = input.get(i);
        Object[] temp = new Object[n];
        mergeSort(a, temp, 0, n - 1, cmp);

        DynamicArray<T> out = new DynamicArray<>(Math.max(1, n));
        for (Object o : a) {
            @SuppressWarnings("unchecked")
            T t = (T) o;
            out.add(t);
        }
        return out;
    }

    /** Recursively sorts a[lo..hi]. */
    @SuppressWarnings("unchecked")
    private static <T> void mergeSort(Object[] a, Object[] temp, int lo, int hi, Comparator<T> cmp) {
        if (lo >= hi) return;                 // base case: 0 or 1 element is already sorted
        int mid = lo + (hi - lo) / 2;
        mergeSort(a, temp, lo, mid, cmp);     // sort left half
        mergeSort(a, temp, mid + 1, hi, cmp); // sort right half
        // Already in order (common: the input often comes pre-sorted by title)? Then nothing to merge.
        if (cmp.compare((T) a[mid], (T) a[mid + 1]) <= 0) return;
        merge(a, temp, lo, mid, hi, cmp);     // combine the two sorted halves
    }

    /**
     * Merges a[lo..mid] and a[mid+1..hi]. Only the left half is copied aside:
     * the right half is already in place and is never overwritten before it is
     * read, so half as much copying as copying the whole range.
     */
    @SuppressWarnings("unchecked")
    private static <T> void merge(Object[] a, Object[] temp, int lo, int mid, int hi, Comparator<T> cmp) {
        for (int k = lo; k <= mid; k++) temp[k] = a[k];
        int i = lo, j = mid + 1;
        int k = lo;
        while (i <= mid && j <= hi) {
            if (cmp.compare((T) a[j], (T) temp[i]) < 0) {
                a[k++] = a[j++];
            } else {
                a[k++] = temp[i++]; // equal items: the left one goes first -> stable
            }
        }
        while (i <= mid) a[k++] = temp[i++]; // leftovers of the left half (the right half is already in place)
    }
}
