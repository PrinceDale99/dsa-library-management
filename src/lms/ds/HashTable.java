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
 * which keeps the chains short. The bucket count is always a power of two,
 * so the bucket index is a fast bit mask, and the hash code's high bits are
 * mixed into the low bits first so similar keys do not pile into one bucket.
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

    private Entry<K, V>[] buckets;
    private int size;
    private int resizeAt; // size at which the table doubles (0.75 x buckets)

    public HashTable() {
        this(16);
    }

    @SuppressWarnings("unchecked")
    public HashTable(int capacity) {
        int n = 4;
        while (n < capacity && n < (1 << 29)) n <<= 1; // round up to a power of two
        buckets = (Entry<K, V>[]) new Entry[n];
        resizeAt = n - (n >> 2);
    }

    /** Hash function: mix the high bits of hashCode into the low bits, then mask to the bucket count. */
    private static int indexFor(Object key, int bucketCount) {
        int h = key.hashCode();
        h ^= (h >>> 16);
        return h & (bucketCount - 1);
    }

    /** The entry for key, or null. */
    private Entry<K, V> find(K key) {
        for (Entry<K, V> e = buckets[indexFor(key, buckets.length)]; e != null; e = e.next) {
            if (e.key.equals(key)) return e;
        }
        return null;
    }

    /** Inserts or replaces the value for key. */
    public void put(K key, V value) {
        Entry<K, V> existing = find(key);
        if (existing != null) {
            existing.value = value; // key already exists: replace
            return;
        }
        int idx = indexFor(key, buckets.length);
        buckets[idx] = new Entry<>(key, value, buckets[idx]); // insert at head of chain
        size++;
        if (size > resizeAt) {
            resize();
        }
    }

    public V get(K key) {
        Entry<K, V> e = find(key);
        return e == null ? null : e.value;
    }

    public boolean containsKey(K key) {
        return find(key) != null;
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

    /** Doubles the bucket array and relinks every entry (rehashing). No entry objects are re-created. */
    @SuppressWarnings("unchecked")
    private void resize() {
        Entry<K, V>[] old = buckets;
        buckets = (Entry<K, V>[]) new Entry[old.length * 2];
        resizeAt = buckets.length - (buckets.length >> 2);
        for (Entry<K, V> bucket : old) {
            Entry<K, V> e = bucket;
            while (e != null) {
                Entry<K, V> next = e.next;
                int idx = indexFor(e.key, buckets.length);
                e.next = buckets[idx];
                buckets[idx] = e;
                e = next;
            }
        }
    }
}
