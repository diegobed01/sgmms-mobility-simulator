package model.structures;

/**
 * ADT Stack: a LIFO sequence of elements &lt;e1, ..., en&gt; where en is the top.
 * Only the top is accessible.
 * Used for the operator's movement history (RF21) and management actions (RF22).
 *
 * @param <T> element type
 */
public interface IStack<T> {

    /** pre: none. post: the element is the new top, size + 1. Target: O(1). */
    void push(T element);

    /** pre: !isEmpty(), otherwise EmptyStructureException. post: the top is removed and returned, size - 1. Target: O(1). */
    T pop();

    /** pre: !isEmpty(), otherwise EmptyStructureException. post: the stack is unchanged. Target: O(1). */
    T peek();

    boolean isEmpty();

    int size();
}
