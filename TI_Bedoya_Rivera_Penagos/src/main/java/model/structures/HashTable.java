package model.structures;

import java.io.Serializable;
import java.util.Objects;



public class HashTable<K, V> implements IHashTable<K, V>, Serializable{
    private static final long serialVersionUID = 1L;

    public static final double MAX_LOAD_FACTOR = 0.75;
    private static final int DEFAULT_CAPACITY = 11;

    /** (key, value) pair stored in a bucket. */
    private static class Entry<K, V> implements Serializable {
        private static final long serialVersionUID = 1L;
        private final K key;
        private V value;

        Entry(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private LinkedList<Entry<K, V>>[] buckets;
    private int size;

    public HashTable() {
        this(DEFAULT_CAPACITY);
    }

    /** @param initialCapacity initial capacity; rounded up to the next prime. */
    public HashTable(int initialCapacity) {
        buckets = createBuckets(nextPrime(Math.max(initialCapacity, 2)));
    }

    @SuppressWarnings("unchecked")
    private LinkedList<Entry<K, V>>[] createBuckets(int capacity) {
        LinkedList<Entry<K, V>>[] array = (LinkedList<Entry<K, V>>[]) new LinkedList[capacity];
        for (int i = 0; i < capacity; i++) {
            array[i] = new LinkedList<>();
        }
        return array;
    }

    // ---------------------------------------------------------------- hashing

    /** Computes the bucket of a key. Package-private so the tests can force collisions. O(1). */
    int indexFor(K key) {
        int h = key.hashCode();
        h = h ^ (h >>> 16);
        return (h & 0x7FFFFFFF) % buckets.length;
    }

    /** Looks for the entry of a key in its bucket. O(1 + alpha) average, O(n) worst. */
    private Entry<K, V> findEntry(K key) {
        for (Entry<K, V> e : buckets[indexFor(key)]) {
            if (e.key.equals(key)) {
                return e;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- operations

    /**
     * Inserts or replaces the value of a key.
     * <p>Time: best O(1) (empty bucket), average O(1): it computes the index in O(1) and walks a
     * chain whose expected length is alpha &lt;= 0.75. Worst case O(n), when every key is in the
     * same bucket. A rehash costs O(n), but since capacity doubles, its amortized
     * cost per insertion is O(1). Space: O(1) extra (O(n) during a rehash).</p>
     *
     * @throws NullPointerException if key is null
     */
    @Override
    public void put(K key, V value) {
        Objects.requireNonNull(key, "The key cannot be null");
        Entry<K, V> existing = findEntry(key);
        if (existing != null) {
            existing.value = value;
            return;
        }
        buckets[indexFor(key)].addFirst(new Entry<>(key, value));
        size++;
        if (loadFactor() > MAX_LOAD_FACTOR) {
            rehash();
        }
    }

    /**
     * Gets the value associated with a key.
     * <p>Time: best O(1) (the key is first in its bucket), average O(1), worst O(n).
     * Space: O(1).</p>
     *
     * @return the value, or null if the key does not exist
     */
    @Override
    public V get(K key) {
        Objects.requireNonNull(key, "The key cannot be null");
        Entry<K, V> e = findEntry(key);
        return e == null ? null : e.value;
    }

    /**
     * Removes a key and returns its value.
     * <p>Time: best O(1) (the key is first in its bucket, or the bucket is empty), average O(1)
     * (chains of expected length alpha &lt;= 0.75), worst O(n) (every key in the same bucket).
     * Space: O(1).</p>
     *
     * @return the removed value, or null if the key did not exist
     */
    @Override
    public V remove(K key) {
        Objects.requireNonNull(key, "The key cannot be null");
        LinkedList<Entry<K, V>> bucket = buckets[indexFor(key)];
        Entry<K, V> e = findEntry(key);
        if (e == null) {
            return null;
        }
        bucket.remove(e);
        size--;
        return e.value;
    }

    /** Time: average O(1), worst O(n). */
    @Override
    public boolean containsKey(K key) {
        Objects.requireNonNull(key, "The key cannot be null");
        return findEntry(key) != null;
    }

    /** Time O(1). */
    @Override
    public int size() {
        return size;
    }

    /** Time O(1). */
    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    /** @return current load factor n / m. */
    public double loadFactor() {
        return (double) size / buckets.length;
    }

    /** @return current number of buckets. */
    public int capacity() {
        return buckets.length;
    }

    /** @return list with every key. Time O(n + m). */
    public LinkedList<K> keys() {
        LinkedList<K> result = new LinkedList<>();
        for (LinkedList<Entry<K, V>> bucket : buckets) {
            for (Entry<K, V> e : bucket) {
                result.addLast(e.key);
            }
        }
        return result;
    }

    /** @return list with every value. Time O(n + m). */
    public LinkedList<V> values() {
        LinkedList<V> result = new LinkedList<>();
        for (LinkedList<Entry<K, V>> bucket : buckets) {
            for (Entry<K, V> e : bucket) {
                result.addLast(e.value);
            }
        }
        return result;
    }

    // ---------------------------------------------------------------- rehash

    /**
     * Doubles the capacity (next prime) and reinserts every entry.
     * Time O(n + m). Space O(m) for the new array.
     */
    private void rehash() {
        LinkedList<Entry<K, V>>[] old = buckets;
        buckets = createBuckets(nextPrime(old.length * 2));
        for (LinkedList<Entry<K, V>> bucket : old) {
            for (Entry<K, V> e : bucket) {
                buckets[indexFor(e.key)].addFirst(e);
            }
        }
    }

    private static int nextPrime(int n) {
        int candidate = n;
        while (!isPrime(candidate)) {
            candidate++;
        }
        return candidate;
    }

    private static boolean isPrime(int n) {
        if (n < 2) return false;
        if (n % 2 == 0) return n == 2;
        for (int i = 3; (long) i * i <= n; i += 2) {
            if (n % i == 0) return false;
        }
        return true;
    }
}
