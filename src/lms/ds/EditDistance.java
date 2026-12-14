package lms.ds;

/**
 * DSA TOPIC: DYNAMIC PROGRAMMING
 * Levenshtein edit distance: the minimum number of single-character
 * insertions, deletions or substitutions needed to turn string a into b.
 *
 * Used for: "Did you mean...?" suggestions when a title search finds
 * nothing (e.g. "Harry Poter" -> "Harry Potter", distance 1).
 *
 * Why DP? The problem has overlapping subproblems: the distance between two
 * prefixes is built from the distances of three shorter prefix pairs.
 * Storing them in a table avoids recomputing the same pairs exponentially
 * many times (which plain recursion would do).
 *
 * Recurrence, dp[i][j] = distance between a[0..i) and b[0..j):
 *   dp[i][0] = i,  dp[0][j] = j
 *   dp[i][j] = dp[i-1][j-1]                          if a[i-1] == b[j-1]
 *            = 1 + min(dp[i-1][j],    // delete
 *                      dp[i][j-1],    // insert
 *                      dp[i-1][j-1])  // substitute     otherwise
 *
 * Space optimization: row i only ever reads row i-1, so instead of the full
 * (m+1) x (n+1) table we keep just two rows and swap them after each row.
 *
 * Complexity: time O(m * n), space O(n) (was O(m * n) with the full table)
 */
public final class EditDistance {

    private EditDistance() {
    }

    public static int compute(String source, String target) {
        int sourceLength = source.length();
        int targetLength = target.length();
        int[] previousRow = new int[targetLength + 1]; // row i-1 of the table
        int[] currentRow = new int[targetLength + 1]; // row i

        for (int column = 0; column <= targetLength; column++) previousRow[column] = column; // row 0: insert all j chars

        for (int row = 1; row <= sourceLength; row++) {
            currentRow[0] = row; // column 0: delete all i chars
            for (int column = 1; column <= targetLength; column++) {
                if (source.charAt(row - 1) == target.charAt(column - 1)) {
                    currentRow[column] = previousRow[column - 1];
                } else {
                    currentRow[column] = 1 + Math.min(previousRow[column - 1],          // substitute
                            Math.min(previousRow[column], currentRow[column - 1]));     // delete, insert
                }
            }
            int[] swapRow = previousRow; // the current row becomes the previous row
            previousRow = currentRow;
            currentRow = swapRow;
        }
        return previousRow[targetLength];
    }

    /**
     * Smallest edit distance between a and ANY prefix of b whose length is
     * within `limit` of a's length, or limit + 1 if every one is farther than
     * `limit` edits away.
     *
     * Two speed-ups over calling compute() several times:
     *  1. One DP run gives the distance to every prefix of b at once: the
     *     last row, entry j, is the distance between a and b[0..j).
     *  2. Early exit: every value in a row is at least the smallest value in
     *     the row above. If a whole row is already above the limit, no later
     *     row can come back under it, so we stop.
     *
     * Complexity: O(|a| * (|a| + limit)) time at worst, usually much less
     * because of the early exit; O(|a| + limit) space.
     */
    public static int prefixDistanceWithin(String source, String target, int limit) {
        int sourceLength = source.length();
        int targetLength = Math.min(target.length(), sourceLength + limit); // longer prefixes can never be within the limit
        int[] previousRow = new int[targetLength + 1];
        int[] currentRow = new int[targetLength + 1];
        for (int column = 0; column <= targetLength; column++) previousRow[column] = column;

        for (int row = 1; row <= sourceLength; row++) {
            currentRow[0] = row;
            int rowMin = currentRow[0];
            for (int column = 1; column <= targetLength; column++) {
                if (source.charAt(row - 1) == target.charAt(column - 1)) {
                    currentRow[column] = previousRow[column - 1];
                } else {
                    currentRow[column] = 1 + Math.min(previousRow[column - 1], Math.min(previousRow[column], currentRow[column - 1]));
                }
                rowMin = Math.min(rowMin, currentRow[column]);
            }
            if (rowMin > limit) return limit + 1; // early exit
            int[] swapRow = previousRow;
            previousRow = currentRow;
            currentRow = swapRow;
        }
        int best = limit + 1;
        for (int column = Math.max(0, sourceLength - limit); column <= targetLength; column++) best = Math.min(best, previousRow[column]);
        return best;
    }
}
