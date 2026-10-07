package model.structures;

    /**
     * ADT LinkedList: a finite sequence of elements &lt;e1, e2, ..., en&gt;, n &gt;= 0.
     * It is the base of every linear structure in the project (Stack, Queue, HashTable buckets).
     *
     * @param <T> element type
     */

    public interface ILinkedList<T> extends Iterable<T> {
    /** Inserts at the beginning. pre: none. post: the element is the new first, size + 1. */
    void addFirst(T element);

    /** Inserts at the end. pre: none. post: the element is the new last, size + 1. */
    void addLast(T element);

    /** Removes and returns the first. pre: !isEmpty(). post: size - 1. */
    T removeFirst();

    /** Returns the first without removing it. pre: !isEmpty(). */
    T getFirst();

    /** Returns the last without removing it. pre: !isEmpty(). */
    T getLast();

    /** Returns the element at a position. pre: 0 &lt;= index &lt; size(). */
    T get(int index);

    /** Removes the first occurrence (by equals). post: true if it was removed, size - 1. */
    boolean remove(T element);

    /** @return true if the element is in the list (by equals). */
    boolean contains(T element);

    int size();

    boolean isEmpty();

    /** post: the list is empty. */
    void clear();
}
