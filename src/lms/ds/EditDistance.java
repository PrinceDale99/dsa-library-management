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

    public static int compute(String a, String b) {
        int m = a.length();
        int n = b.length();
        int[] prev = new int[n + 1]; // row i-1 of the table
        int[] curr = new int[n + 1]; // row i

        for (int j = 0; j <= n; j++) prev[j] = j; // row 0: insert all j chars

        for (int i = 1; i <= m; i++) {
            curr[0] = i; // column 0: delete all i chars
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    curr[j] = prev[j - 1];
                } else {
                    curr[j] = 1 + Math.min(prev[j - 1],          // substitute
                            Math.min(prev[j], curr[j - 1]));     // delete, insert
                }
            }
            int[] tmp = prev; // the current row becomes the previous row
            prev = curr;
            curr = tmp;
        }
        return prev[n];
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
    public static int prefixDistanceWithin(String a, String b, int limit) {
        int m = a.length();
        int n = Math.min(b.length(), m + limit); // longer prefixes can never be within the limit
        int[] prev = new int[n + 1];
        int[] curr = new int[n + 1];
        for (int j = 0; j <= n; j++) prev[j] = j;

        for (int i = 1; i <= m; i++) {
            curr[0] = i;
            int rowMin = curr[0];
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    curr[j] = prev[j - 1];
                } else {
                    curr[j] = 1 + Math.min(prev[j - 1], Math.min(prev[j], curr[j - 1]));
                }
                rowMin = Math.min(rowMin, curr[j]);
            }
            if (rowMin > limit) return limit + 1; // early exit
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        int best = limit + 1;
        for (int j = Math.max(0, m - limit); j <= n; j++) best = Math.min(best, prev[j]);
        return best;
    }
}
