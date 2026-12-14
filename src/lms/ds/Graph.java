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

    public void addVertex(K vertex) {
        if (!adjacency.containsKey(vertex)) {
            adjacency.put(vertex, new HashTable<>(4));
        }
    }

    public boolean hasVertex(K vertex) {
        return adjacency.containsKey(vertex);
    }

    /** Adds an undirected edge u - v (ignored if it already exists or u == v). */
    public void addEdge(K firstVertex, K secondVertex) {
        if (firstVertex.equals(secondVertex)) return;
        addVertex(firstVertex);
        addVertex(secondVertex);
        HashTable<K, Boolean> neighboursOfFirst = adjacency.get(firstVertex);
        if (!neighboursOfFirst.containsKey(secondVertex)) {          // O(1) duplicate check
            neighboursOfFirst.put(secondVertex, Boolean.TRUE);
            adjacency.get(secondVertex).put(firstVertex, Boolean.TRUE);
        }
    }

    public DynamicArray<K> neighbours(K vertex) {
        HashTable<K, Boolean> neighbourSet = adjacency.get(vertex);
        return neighbourSet == null ? new DynamicArray<>() : neighbourSet.keys();
    }

    /** Removes a vertex and every edge touching it. */
    public void removeVertex(K vertex) {
        HashTable<K, Boolean> removedNeighbours = adjacency.remove(vertex);
        if (removedNeighbours == null) return;
        for (K other : removedNeighbours.keys()) {
            HashTable<K, Boolean> otherNeighbours = adjacency.get(other);
            if (otherNeighbours != null) otherNeighbours.remove(vertex); // O(1) per neighbour
        }
    }

    public int vertexCount() {
        return adjacency.size();
    }

    public int edgeCount() {
        int degreeSum = 0;
        for (HashTable<K, Boolean> neighbourSet : adjacency.values()) degreeSum += neighbourSet.size();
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
            int currentDistance = distance.get(current);
            if (currentDistance == maxDistance) continue; // don't expand past the limit
            for (K next : adjacency.get(current).keys()) {
                if (!distance.containsKey(next)) {
                    distance.put(next, currentDistance + 1);
                    result.add(new Visit<>(next, currentDistance + 1));
                    queue.enqueue(next);
                }
            }
        }
        return result;
    }
}
