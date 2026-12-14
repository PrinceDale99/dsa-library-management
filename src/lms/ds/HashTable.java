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
        int bucketCount = 4;
        while (bucketCount < capacity && bucketCount < (1 << 29)) bucketCount <<= 1; // round up to a power of two
        buckets = (Entry<K, V>[]) new Entry[bucketCount];
        resizeAt = bucketCount - (bucketCount >> 2);
    }

    /** Hash function: mix the high bits of hashCode into the low bits, then mask to the bucket count. */
    private static int indexFor(Object key, int bucketCount) {
        int hash = key.hashCode();
        hash ^= (hash >>> 16);
        return hash & (bucketCount - 1);
    }

    /** The entry for key, or null. */
    private Entry<K, V> find(K key) {
        for (Entry<K, V> entry = buckets[indexFor(key, buckets.length)]; entry != null; entry = entry.next) {
            if (entry.key.equals(key)) return entry;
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
        int bucketIndex = indexFor(key, buckets.length);
        buckets[bucketIndex] = new Entry<>(key, value, buckets[bucketIndex]); // insert at head of chain
        size++;
        if (size > resizeAt) {
            resize();
        }
    }

    public V get(K key) {
        Entry<K, V> entry = find(key);
        return entry == null ? null : entry.value;
    }

    public boolean containsKey(K key) {
        return find(key) != null;
    }

    /** Removes key and returns its value, or null if it was not present. */
    public V remove(K key) {
        int bucketIndex = indexFor(key, buckets.length);
        Entry<K, V> prev = null;
        for (Entry<K, V> entry = buckets[bucketIndex]; entry != null; prev = entry, entry = entry.next) {
            if (entry.key.equals(key)) {
                if (prev == null) {
                    buckets[bucketIndex] = entry.next;
                } else {
                    prev.next = entry.next;
                }
                size--;
                return entry.value;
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
            for (Entry<K, V> entry = bucket; entry != null; entry = entry.next) {
                out.add(entry.key);
            }
        }
        return out;
    }

    /** All values (in no particular order). */
    public DynamicArray<V> values() {
        DynamicArray<V> out = new DynamicArray<>(Math.max(1, size));
        for (Entry<K, V> bucket : buckets) {
            for (Entry<K, V> entry = bucket; entry != null; entry = entry.next) {
                out.add(entry.value);
            }
        }
        return out;
    }

    /** Doubles the bucket array and relinks every entry (rehashing). No entry objects are re-created. */
    @SuppressWarnings("unchecked")
    private void resize() {
        Entry<K, V>[] oldBuckets = buckets;
        buckets = (Entry<K, V>[]) new Entry[oldBuckets.length * 2];
        resizeAt = buckets.length - (buckets.length >> 2);
        for (Entry<K, V> bucket : oldBuckets) {
            Entry<K, V> entry = bucket;
            while (entry != null) {
                Entry<K, V> next = entry.next;
                int bucketIndex = indexFor(entry.key, buckets.length);
                entry.next = buckets[bucketIndex];
                buckets[bucketIndex] = entry;
                entry = next;
            }
        }
    }
}
