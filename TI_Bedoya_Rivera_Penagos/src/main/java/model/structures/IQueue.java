package model.structures;

public interface IQueue<T> {
    /** pre: none. post: the element is at the back, size + 1. Target: O(1). */
    void enqueue(T element);

    /** pre: !isEmpty(), otherwise EmptyStructureException. post: the front is removed and returned. Target: O(1). */
    T dequeue();

    /** pre: !isEmpty(), otherwise EmptyStructureException. post: the queue is unchanged. Target: O(1). */
    T front();

    /** Removes a specific element (needed when an incident gets a vehicle). @return true if it was removed. */
    boolean remove(T element);

    boolean isEmpty();

    int size();
}
