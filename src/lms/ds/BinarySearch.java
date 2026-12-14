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
     * Lower bound: returns the first position where isBefore(items[position]) is FALSE.
     * The array must be "partitioned": all items where isBefore is true come
     * first, then all items where it is false. A sorted array always is.
     * Returns a.size() if every item is "before".
     */
    public static <T> int lowerBound(DynamicArray<T> items, Predicate<T> isBefore) {
        int low = 0;
        int high = items.size(); // search space is [lo, hi)
        while (low < high) {
            int middle = low + (high - low) / 2;
            if (isBefore.test(items.get(middle))) {
                low = middle + 1; // answer is to the right of mid
            } else {
                high = middle;     // mid could be the answer; keep it
            }
        }
        return low;
    }
}
