package lms.ds;

/**
 * DSA TOPIC: HASHING
 * A hash table using separate chaining (each bucket is a small linked chain).
 *
 * Used for: ISBN -> Book, Borrower ID -> Borrower, and the graph's
 * adjacency lists (ISBN -> neighbours).
 *
 * Why hashing? Looking up a book by ISBN is the most frequent operation in a
 * library. A hash table does it in O(1) on average, instead of O(n) scanning.
 *
 * Complexity (average): put / get / remove / containsKey ... O(1)
 * Worst case (all keys collide) ................................. O(n)
 * The table doubles when load factor (size / buckets) passes 0.75,
 * which keeps the chains short.
 */
public class HashTable<K, V> {

    private static class Entry<K, V> {
        final K key;
        V value;
        Entry<K, V> next;

        Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private static final double MAX_LOAD_FACTOR = 0.75;

    private Entry<K, V>[] buckets;
    private int size;

    public HashTable() {
        this(16);
    }

    @SuppressWarnings("unchecked")
    public HashTable(int capacity) {
        buckets = (Entry<K, V>[]) new Entry[Math.max(4, capacity)];
    }

    /** Hash function: key's hashCode, made non-negative, modulo bucket count. */
    private int indexFor(K key, int bucketCount) {
        return (key.hashCode() & 0x7fffffff) % bucketCount;
    }

    /** Inserts or replaces the value for key. */
    public void put(K key, V value) {
        int idx = indexFor(key, buckets.length);
        for (Entry<K, V> e = buckets[idx]; e != null; e = e.next) {
            if (e.key.equals(key)) {
                e.value = value; // key already exists: replace
                return;
            }
        }
        buckets[idx] = new Entry<>(key, value, buckets[idx]); // insert at head of chain
        size++;
        if ((double) size / buckets.length > MAX_LOAD_FACTOR) {
            resize();
        }
    }

    public V get(K key) {
        int idx = indexFor(key, buckets.length);
        for (Entry<K, V> e = buckets[idx]; e != null; e = e.next) {
            if (e.key.equals(key)) {
                return e.value;
            }
        }
        return null;
    }

    public boolean containsKey(K key) {
        return get(key) != null;
    }

    /** Removes key and returns its value, or null if it was not present. */
    public V remove(K key) {
        int idx = indexFor(key, buckets.length);
        Entry<K, V> prev = null;
        for (Entry<K, V> e = buckets[idx]; e != null; prev = e, e = e.next) {
            if (e.key.equals(key)) {
                if (prev == null) {
                    buckets[idx] = e.next;
                } else {
                    prev.next = e.next;
                }
                size--;
                return e.value;
            }
        }
        return null;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** All keys (in no particular order). */
    public DynamicArray<K> keys() {
        DynamicArray<K> out = new DynamicArray<>(Math.max(1, size));
        for (Entry<K, V> bucket : buckets) {
            for (Entry<K, V> e = bucket; e != null; e = e.next) {
                out.add(e.key);
            }
        }
        return out;
    }

    /** All values (in no particular order). */
    public DynamicArray<V> values() {
        DynamicArray<V> out = new DynamicArray<>(Math.max(1, size));
        for (Entry<K, V> bucket : buckets) {
            for (Entry<K, V> e = bucket; e != null; e = e.next) {
                out.add(e.value);
            }
        }
        return out;
    }

    /** Doubles the bucket array and re-inserts every entry (rehashing). */
    @SuppressWarnings("unchecked")
    private void resize() {
        Entry<K, V>[] old = buckets;
        buckets = (Entry<K, V>[]) new Entry[old.length * 2];
        for (Entry<K, V> bucket : old) {
            for (Entry<K, V> e = bucket; e != null; e = e.next) {
                int idx = indexFor(e.key, buckets.length);
                buckets[idx] = new Entry<>(e.key, e.value, buckets[idx]);
            }
        }
    }
}
