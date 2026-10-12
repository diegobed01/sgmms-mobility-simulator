package model.structures;

import exceptions.EmptyStructureException;

import java.io.Serializable;

/**
 * Generic LIFO stack built on the custom {@link LinkedList}.
 * <p>
 * Design: the <b>top of the stack is the head of the list</b>, so push = addFirst and
 * pop = removeFirst, both O(1). If the top were the tail, pop would be O(n): a singly
 * linked list cannot reach the second-to-last node without traversing the whole list.
 * </p>
 * Uses: RF21 (operator movement history + undo) and RF22 (operator actions).
 *
 * @param <T> element type
 */
public class Stack<T> implements IStack<T>, Serializable {

    private static final long serialVersionUID = 1L;

    private final LinkedList<T> list = new LinkedList<>();

    /**
     * Pushes an element on the top.
     * <p>Time: best/average/worst O(1), a single {@code addFirst}. Space: O(1) extra
     * (one node); the whole stack uses O(n).</p>
     */
    @Override
    public void push(T element) {
        list.addFirst(element);
    }

    /**
     * Pops and returns the top.
     * <p>Time: best/average/worst O(1), a single {@code removeFirst}. Space: O(1).</p>
     *
     * @throws EmptyStructureException if the stack is empty
     */
    @Override
    public T pop() {
        if (isEmpty()) {
            throw new EmptyStructureException("La pila está vacía.");
        }
        return list.removeFirst();
    }

    /**
     * Returns the top without removing it.
     * <p>Time: best/average/worst O(1). Space: O(1).</p>
     *
     * @throws EmptyStructureException if the stack is empty
     */
    @Override
    public T peek() {
        if (isEmpty()) {
            throw new EmptyStructureException("La pila está vacía.");
        }
        return list.getFirst();
    }

    /** Time O(1). */
    @Override
    public boolean isEmpty() {
        return list.isEmpty();
    }

    /** Time O(1). */
    @Override
    public int size() {
        return list.size();
    }

    @Override
    public String toString() {
        return "Stack(top->)" + list;
    }
}
