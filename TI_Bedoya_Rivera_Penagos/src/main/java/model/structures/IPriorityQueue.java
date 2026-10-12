package model.structures;

public interface IPriorityQueue<T>  {
    /** pre: element != null. post: the element is inserted and the heap property holds. Target: O(log n). */
    void insert(T element);

    /** pre: !isEmpty(), otherwise EmptyStructureException. post: the maximum is removed and returned. Target: O(log n). */
    T extractMax();

    /** pre: !isEmpty(), otherwise EmptyStructureException. post: the heap is unchanged. Target: O(1). */
    T peekMax();

    /** Removes a specific element (e.g. an incident resolved outside "attend next"). @return true if it was removed. */
    boolean remove(T element);

    boolean isEmpty();

    int size();
}
