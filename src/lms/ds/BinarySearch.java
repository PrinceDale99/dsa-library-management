package lms.ds;

import java.util.function.Predicate;

/**
 * DSA TOPIC: SEARCHING (binary search)
 *
 * Used for: finding borrowing records in a date range. The transaction log
 * is appended in time order, so it is ALREADY SORTED by borrow date. Binary
 * search finds where a date range starts without scanning the whole log.
 *
 * Complexity: O(log n) to find the start of the range
 * (compare: linear search would be O(n)).
 */
public final class BinarySearch {

    private BinarySearch() {
    }

    /**
     * Lower bound: returns the first index i where isBefore(a[i]) is FALSE.
     * The array must be "partitioned": all items where isBefore is true come
     * first, then all items where it is false. A sorted array always is.
     * Returns a.size() if every item is "before".
     */
    public static <T> int lowerBound(DynamicArray<T> a, Predicate<T> isBefore) {
        int lo = 0;
        int hi = a.size(); // search space is [lo, hi)
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (isBefore.test(a.get(mid))) {
                lo = mid + 1; // answer is to the right of mid
            } else {
                hi = mid;     // mid could be the answer; keep it
            }
        }
        return lo;
    }
}
