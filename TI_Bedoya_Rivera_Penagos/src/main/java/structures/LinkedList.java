package structures;

import exceptions.EmptyStructureException;
import structures.ILinkedList;
import java.io.Serializable;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;








public class LinkedList<T> implements ILinkedList<T>, Serializable{
    private static final long serialVersionUID = 1L;

    /** Node of the list. */
    private static class Node<T> implements Serializable {
        private static final long serialVersionUID = 1L;
        private T value;
        private Node<T> next;

        Node(T value) {
            this.value = value;
        }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    /**
     * Inserts at the beginning.
     * <p>Time: best/average/worst O(1). It only creates one node and reassigns {@code head}.
     * Space: O(1).</p>
     */
    @Override
    public void addFirst(T element) {
        Node<T> node = new Node<>(element);
        node.next = head;
        head = node;
        if (tail == null) {
            tail = node;
        }
        size++;
    }

    /**
     * Inserts at the end.
     * <p>Time: best/average/worst O(1). Thanks to the {@code tail} reference there is
     * no need to traverse the list. Space: O(1).</p>
     */
    @Override
    public void addLast(T element) {
        Node<T> node = new Node<>(element);
        if (tail == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    /**
     * Removes and returns the first element.
     * <p>Time: best/average/worst O(1). Space: O(1).</p>
     *
     * @throws EmptyStructureException if the list is empty
     */
    @Override
    public T removeFirst() {
        if (isEmpty()) {
            throw new EmptyStructureException("The list is empty");
        }
        T value = head.value;
        head = head.next;
        if (head == null) {
            tail = null;
        }
        size--;
        return value;
    }

    /** Time O(1). @throws EmptyStructureException if the list is empty */
    @Override
    public T getFirst() {
        if (isEmpty()) {
            throw new EmptyStructureException("The list is empty");
        }
        return head.value;
    }

    /** Time O(1) thanks to {@code tail}. @throws EmptyStructureException if the list is empty */
    @Override
    public T getLast() {
        if (isEmpty()) {
            throw new EmptyStructureException("The list is empty");
        }
        return tail.value;
    }

    /**
     * Returns the element at position {@code index}.
     * <p>Time: best O(1) (index 0), average and worst O(n), because it walks
     * {@code index} nodes from the head. Space: O(1).</p>
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    @Override
    public T get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
        Node<T> current = head;
        for (int i = 0; i < index; i++) {
            current = current.next;
        }
        return current.value;
    }

    /**
     * Removes the first occurrence of the element (compared with equals).
     * <p>Time: best O(1) (it is the head), average and worst O(n) (in the middle,
     * at the end, or missing). It keeps a reference to the previous node so it
     * can unlink the found node. Space: O(1).</p>
     *
     * @return true if it was found and removed
     */
    @Override
    public boolean remove(T element) {
        Node<T> previous = null;
        Node<T> current = head;
        while (current != null) {
            if (Objects.equals(current.value, element)) {
                if (previous == null) {
                    head = current.next;
                } else {
                    previous.next = current.next;
                }
                if (current == tail) {
                    tail = previous;
                }
                size--;
                return true;
            }
            previous = current;
            current = current.next;
        }
        return false;
    }

    /** Time: best O(1), average and worst O(n) (linear search). Space O(1). */
    @Override
    public boolean contains(T element) {
        for (Node<T> n = head; n != null; n = n.next) {
            if (Objects.equals(n.value, element)) {
                return true;
            }
        }
        return false;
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

    /** Time O(1) (the garbage collector frees the nodes). */
    @Override
    public void clear() {
        head = null;
        tail = null;
        size = 0;
    }

    /** Traversal from head to tail. Each call to next() is O(1); a full traversal is O(n). */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private Node<T> current = head;

            @Override
            public boolean hasNext() {
                return current != null;
            }

            @Override
            public T next() {
                if (current == null) {
                    throw new NoSuchElementException();
                }
                T value = current.value;
                current = current.next;
                return value;
            }
        };
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (Node<T> n = head; n != null; n = n.next) {
            sb.append(n.value);
            if (n.next != null) {
                sb.append(", ");
            }
        }
        return sb.append("]").toString();
    }
}
