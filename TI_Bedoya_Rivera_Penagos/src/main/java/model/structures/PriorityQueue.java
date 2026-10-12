package model.structures;
import exceptions.EmptyStructureException;

import java.io.Serializable;
import java.util.Comparator;
import java.util.Objects;

public class PriorityQueue<T> implements IPriorityQueue<T>, Serializable  {
    private static final long serialVersionUID = 1L;
    private static final int DEFAULT_CAPACITY = 16;

    private final Comparator<? super T> comparator;
    private Object[] heap;
    private int size;

    /** @param comparator priority criterion; compare(a, b) &gt; 0 means a has more priority */
    public PriorityQueue(Comparator<? super T> comparator) {
        this.comparator = Objects.requireNonNull(comparator, "comparator");
        this.heap = new Object[DEFAULT_CAPACITY];
    }

    /**
     * Inserts an element.
     * <p>Time: best O(1) (the new element has less priority than its parent and does
     * not move up). Average and worst O(log n): the element is placed at the end and
     * moves up (siftUp) at most the height of the tree, floor(log2 n). When the array
     * is full it grows to double size in O(n), which is amortized O(1).
     * Space: O(1) extra.</p>
     */
    @Override
    public void insert(T element) {
        Objects.requireNonNull(element, "The element cannot be null");
        ensureCapacity();
        heap[size] = element;
        siftUp(size);
        size++;
    }

    /**
     * Extracts the element with the highest priority.
     * <p>Time: best O(1) (one or two elements), average and worst O(log n). The root is
     * swapped with the last element, which then moves down (siftDown) through at most
     * log2 n levels. Space: O(1).</p>
     *
     * @throws EmptyStructureException if the queue is empty
     */
    @Override
    public T extractMax() {
        if (isEmpty()) {
            throw new EmptyStructureException("The priority queue is empty");
        }
        T max = elementAt(0);
        size--;
        heap[0] = heap[size];
        heap[size] = null;
        if (size > 0) {
            siftDown(0);
        }
        return max;
    }

    /**
     * Returns the element with the highest priority without removing it.
     * <p>Time: O(1) in every case. The maximum is always at the root, heap[0].
     * Space: O(1).</p>
     *
     * @throws EmptyStructureException if the queue is empty
     */
    @Override
    public T peekMax() {
        if (isEmpty()) {
            throw new EmptyStructureException("The priority queue is empty");
        }
        return elementAt(0);
    }

    /**
     * Removes a specific element, for example an incident resolved from the panel
     * that was not the maximum.
     * <p>Time: O(n) to find it (the heap is not ordered for searching) + O(log n) to
     * restore the heap property, so O(n) overall. Space: O(1).</p>
     */
    @Override
    public boolean remove(T element) {
        int index = indexOf(element);
        if (index < 0) {
            return false;
        }
        size--;
        if (index != size) {
            heap[index] = heap[size];
            heap[size] = null;
            siftDown(index);
            siftUp(index);
        } else {
            heap[size] = null;
        }
        return true;
    }

    /** Time O(n). */
    public boolean contains(T element) {
        return indexOf(element) >= 0;
    }

    /** Time O(1). */
    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    /** Time O(1). */
    @Override
    public int size() {
        return size;
    }

    // ---------------------------------------------------------------- heap helpers

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (comparator.compare(elementAt(i), elementAt(parent)) <= 0) {
                break;
            }
            swap(i, parent);
            i = parent;
        }
    }

    private void siftDown(int i) {
        while (true) {
            int left = 2 * i + 1;
            int right = left + 1;
            int largest = i;
            if (left < size && comparator.compare(elementAt(left), elementAt(largest)) > 0) {
                largest = left;
            }
            if (right < size && comparator.compare(elementAt(right), elementAt(largest)) > 0) {
                largest = right;
            }
            if (largest == i) {
                return;
            }
            swap(i, largest);
            i = largest;
        }
    }

    private int indexOf(T element) {
        for (int i = 0; i < size; i++) {
            if (Objects.equals(heap[i], element)) {
                return i;
            }
        }
        return -1;
    }

    private void ensureCapacity() {
        if (size == heap.length) {
            Object[] bigger = new Object[heap.length * 2];
            System.arraycopy(heap, 0, bigger, 0, size);
            heap = bigger;
        }
    }

    private void swap(int i, int j) {
        Object tmp = heap[i];
        heap[i] = heap[j];
        heap[j] = tmp;
    }

    @SuppressWarnings("unchecked")
    private T elementAt(int i) {
        return (T) heap[i];
    }
}
