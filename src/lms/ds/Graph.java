package lms.ds;

/**
 * DSA TOPICS: GRAPHS + BFS
 * An undirected, unweighted graph stored as an adjacency list. Each vertex's
 * neighbours are kept in a hash table used as a SET (neighbour -> true), so
 * checking "is this edge already there?" is O(1) instead of scanning a list.
 *
 * Used for: the "Readers also borrowed" recommendation feature.
 *   Vertex = a book (by ISBN)
 *   Edge   = at least one borrower has borrowed BOTH books
 *
 * Why BFS? BFS visits vertices in order of distance from the start:
 * first the books borrowed by the same readers (distance 1), then books
 * linked to those (distance 2). Closer = more related, so BFS order is
 * exactly the recommendation order we want.
 *
 * Complexity:
 *   addEdge ....................... O(1) average (hash-set duplicate check)
 *   removeVertex .................. O(degree)
 *   BFS ........................... O(V + E)
 */
public class Graph<K> {

    /** One BFS result: a vertex and how many edges away it is from the start. */
    public record Visit<K>(K vertex, int distance) {
    }

    private final HashTable<K, HashTable<K, Boolean>> adjacency = new HashTable<>();

    public void addVertex(K v) {
        if (!adjacency.containsKey(v)) {
            adjacency.put(v, new HashTable<>(4));
        }
    }

    public boolean hasVertex(K v) {
        return adjacency.containsKey(v);
    }

    /** Adds an undirected edge u - v (ignored if it already exists or u == v). */
    public void addEdge(K u, K v) {
        if (u.equals(v)) return;
        addVertex(u);
        addVertex(v);
        HashTable<K, Boolean> nu = adjacency.get(u);
        if (!nu.containsKey(v)) {          // O(1) duplicate check
            nu.put(v, Boolean.TRUE);
            adjacency.get(v).put(u, Boolean.TRUE);
        }
    }

    public DynamicArray<K> neighbours(K v) {
        HashTable<K, Boolean> n = adjacency.get(v);
        return n == null ? new DynamicArray<>() : n.keys();
    }

    /** Removes a vertex and every edge touching it. */
    public void removeVertex(K v) {
        HashTable<K, Boolean> n = adjacency.remove(v);
        if (n == null) return;
        for (K other : n.keys()) {
            HashTable<K, Boolean> set = adjacency.get(other);
            if (set != null) set.remove(v); // O(1) per neighbour
        }
    }

    public int vertexCount() {
        return adjacency.size();
    }

    public int edgeCount() {
        int degreeSum = 0;
        for (HashTable<K, Boolean> set : adjacency.values()) degreeSum += set.size();
        return degreeSum / 2;
    }

    /**
     * Breadth-first search from start, up to maxDistance edges away.
     * Returns every reached vertex (excluding start) in BFS order.
     */
    public DynamicArray<Visit<K>> bfs(K start, int maxDistance) {
        DynamicArray<Visit<K>> result = new DynamicArray<>();
        if (!adjacency.containsKey(start)) return result;

        HashTable<K, Integer> distance = new HashTable<>(); // also acts as the "visited" set
        LinkedQueue<K> queue = new LinkedQueue<>();          // BFS uses a queue
        distance.put(start, 0);
        queue.enqueue(start);

        while (!queue.isEmpty()) {
            K current = queue.dequeue();
            int d = distance.get(current);
            if (d == maxDistance) continue; // don't expand past the limit
            for (K next : adjacency.get(current).keys()) {
                if (!distance.containsKey(next)) {
                    distance.put(next, d + 1);
                    result.add(new Visit<>(next, d + 1));
                    queue.enqueue(next);
                }
            }
        }
        return result;
    }
}
