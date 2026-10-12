package model.structures;
import exceptions.EmptyStructureException;

import java.io.Serializable;

public class Queue<T> implements IQueue<T>, Serializable {

    private static final long serialVersionUID = 1L;

    private final LinkedList<T> list = new LinkedList<>();

    /**
     * Adds at the back.
     * <p>Time: best/average/worst O(1). It does not traverse the list because it uses
     * the {@code tail} reference. Space: O(1) extra.</p>
     */
    @Override
    public void enqueue(T element) {
        list.addLast(element);
    }

    /**
     * Removes and returns the front.
     * <p>Time: best/average/worst O(1). Space: O(1).</p>
     *
     * @throws EmptyStructureException if the queue is empty
     */
    @Override
    public T dequeue() {
        if (isEmpty()) {
            throw new EmptyStructureException("The queue is empty");
        }
        return list.removeFirst();
    }

    /**
     * Returns the front without removing it.
     * <p>Time: O(1) in every case. Space: O(1).</p>
     *
     * @throws EmptyStructureException if the queue is empty
     */
    @Override
    public T front() {
        if (isEmpty()) {
            throw new EmptyStructureException("The queue is empty");
        }
        return list.getFirst();
    }

    /**
     * Removes a specific element, for example an incident that got a vehicle
     * without being at the front.
     * <p>Time: best O(1) (it is the front), average and worst O(n). Space: O(1).</p>
     */
    @Override
    public boolean remove(T element) {
        return list.remove(element);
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
        return "Queue(front->)" + list;
    }
}
