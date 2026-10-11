package model.structures;

/**
 * ADT HashTable: a set of (key, value) pairs with unique keys.
 * Collisions are resolved by chaining with the custom LinkedList; it rehashes
 * when the load factor exceeds 0.75.
 * Used for vehicles by ID (RF25) and incidents by ID (RF26).
 *
 * @param <K> key type
 * @param <V> value type
 */

public interface IHashTable<K, V>  {
    /** pre: key != null. post: key -&gt; value; replaces the old value if the key existed. O(1) average. */
    void put(K key, V value);

    /** pre: key != null. @return the associated value, or null if it does not exist. O(1) average. */
    V get(K key);

    /** pre: key != null. post: the pair is removed. @return the removed value or null. O(1) average. */
    V remove(K key);

    /** @return true if the key exists. O(1) average. */
    boolean containsKey(K key);

    int size();

    boolean isEmpty();
}
