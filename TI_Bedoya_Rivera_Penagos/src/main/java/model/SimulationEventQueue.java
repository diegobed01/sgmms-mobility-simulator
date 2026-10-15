package model;

import model.structures.Queue;

import java.io.Serializable;

/**
 * FIFO queue of simulation events (RF24), built on the custom {@link Queue}.
 * The managers publish events (incident created, vehicle assigned, status change, resolution)
 * and the GUI consumes them in arrival order to keep the indicators updated.
 * <p>
 * Every method is {@code synchronized} because the queue is a shared resource: in APO II the
 * simulation thread produces events while the JavaFX thread consumes them (RF20).
 * </p>
 */
public class SimulationEventQueue implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Queue<SimulationEvent> events = new Queue<>();

    /**
     * Enqueues a new event at the back.
     * <p>Time: O(1) in every case (enqueue = addLast with tail reference). Space: O(1).</p>
     */
    public synchronized void publish(EventType type, String message, int time) {
        events.enqueue(new SimulationEvent(type, message, time));
    }

    /**
     * Removes and returns the oldest pending event.
     * <p>Time: O(1) in every case. Space: O(1).</p>
     *
     * @return the next event, or null if there are no pending events
     */
    public synchronized SimulationEvent poll() {
        return events.isEmpty() ? null : events.dequeue();
    }

    /** @return the next event without removing it, or null. Time O(1). */
    public synchronized SimulationEvent peek() {
        return events.isEmpty() ? null : events.front();
    }

    public synchronized int size() {
        return events.size();
    }

    public synchronized boolean isEmpty() {
        return events.isEmpty();
    }
}
