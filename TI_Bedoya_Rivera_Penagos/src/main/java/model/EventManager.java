package model;

import exceptions.InvalidEventException;
import exceptions.InvalidIndicatorDataException;
import model.structures.LinkedList;
import model.structures.PriorityQueue;

/**
 * Registers and processes the events of the simulation (RF-18).
 * <p>
 * The pending events live in a priority queue (the project's own {@link PriorityQueue}) ordered by
 * the instant in which they occurred: the earliest event is always processed first, and events with
 * the same instant keep their arrival order. The queue is a shared resource (RF-20): the threads of
 * the simulation register events while another one processes them, so every public method is
 * {@code synchronized}.
 * </p>
 * <p>
 * The indicators (RF-13) are refreshed each time an event is processed. Before the first processed
 * event they are all zero.
 * </p>
 * <p>
 * The lists received in the constructor are kept by reference (they are the live incidents and
 * vehicles of the simulation, which this class only reads). The manager does not lock them, so the
 * owners of those lists must not modify them in the exact moment an event is registered or processed
 * unless they synchronize with the manager.
 * </p>
 */
public class EventManager {

    /** A registered event plus its arrival number, used to break ties between equal instants. */
    private static class PendingEvent {
        private final SimulationEvent event;
        private final long arrival;

        private PendingEvent(SimulationEvent event, long arrival) {
            this.event = event;
            this.arrival = arrival;
        }
    }

    private final LinkedList<Incident> incidents;
    private final LinkedList<Vehicle> vehicles;
    private final IndicatorService indicatorService = new IndicatorService();
    // compare(a, b) > 0 means "a has more priority": earlier instant first, then earlier arrival.
    private final PriorityQueue<PendingEvent> pending = new PriorityQueue<>((a, b) -> {
        int byTime = Integer.compare(b.event.getTime(), a.event.getTime());
        return byTime != 0 ? byTime : Long.compare(b.arrival, a.arrival);
    });
    private long arrivals;
    private int score;

    /**
     * Creates an empty event manager that validates targets against the given lists. The lists are
     * kept by reference, not copied.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @param incidents incidents that exist in the simulation (an incident event is valid only if its target is here)
     * @param vehicles  vehicles that exist in the simulation (a vehicle event is valid only if its target is here)
     * @throws InvalidEventException if a list is null
     */
    public EventManager(LinkedList<Incident> incidents, LinkedList<Vehicle> vehicles) {
        if (incidents == null || vehicles == null) {
            throw new InvalidEventException("Las listas de incidentes y vehículos no pueden ser nulas.");
        }
        this.incidents = incidents;
        this.vehicles = vehicles;
    }

    /**
     * Registers a valid event as pending. An invalid event is discarded and does not affect the
     * pending ones.
     * <p>Time: O(i) or O(v) to check that the target exists (i incidents, v vehicles) plus O(log n)
     * to insert in the heap of n pending events; best case O(1) when the target is the first
     * element and the event does not move up. Space: O(1).</p>
     *
     * @return the registered event (the same instance)
     * @throws InvalidEventException if the event or its type is null, the instant is negative, the
     *                               target ID is null or empty, or the target does not exist
     */
    public synchronized SimulationEvent registerEvent(SimulationEvent event) {
        if (event == null) {
            throw new InvalidEventException("El evento no puede ser nulo.");
        }
        if (event.getType() == null) {
            throw new InvalidEventException("El evento no tiene tipo.");
        }
        if (event.getTime() < 0) {
            throw new InvalidEventException("El instante del evento no puede ser negativo: " + event.getTime() + ".");
        }
        String targetId = event.getTargetId();
        if (targetId == null || targetId.trim().isEmpty()) {
            throw new InvalidEventException("El evento " + event.getType() + " no indica el elemento al que se refiere.");
        }
        if (!targetExists(event.getType(), targetId)) {
            throw new InvalidEventException("El evento " + event.getType() + " referencia un elemento que no existe: "
                    + targetId + ".");
        }
        pending.insert(new PendingEvent(event, arrivals++));
        return event;
    }

    /**
     * Takes the pending event that occurred first, removes it from the pending ones and refreshes
     * the indicators.
     * <p>Time: O(log n) to extract from the heap plus O(i + v) to refresh the indicators; best case
     * O(1) when there are no pending events. Space: O(i) for the list of active incidents.</p>
     *
     * @return the processed event, or null if there are no pending events
     */
    public synchronized SimulationEvent processNextEvent() {
        if (pending.isEmpty()) {
            return null;
        }
        SimulationEvent event = pending.extractMax().event;
        refreshIndicators();
        return event;
    }

    /** @return how many events are waiting to be processed. Time O(1). */
    public synchronized int getPendingCount() {
        return pending.size();
    }

    /** @return the indicators as they were after the last processed event. Time O(1). */
    public synchronized Indicators getIndicators() {
        return indicatorService.getIndicators();
    }

    /**
     * Sets the operator score that the indicators will show from the next processed event on.
     * Time O(1).
     *
     * @throws InvalidEventException if the score is negative
     */
    public synchronized void setScore(int score) {
        if (score < 0) {
            throw new InvalidEventException("El puntaje no puede ser negativo: " + score + ".");
        }
        this.score = score;
    }

    private boolean targetExists(EventType type, String targetId) {
        if (type == EventType.INCIDENT_GENERATED || type == EventType.INCIDENT_RESOLVED) {
            for (Incident incident : incidents) {
                if (incident != null && targetId.equals(incident.getId())) {
                    return true;
                }
            }
            return false;
        }
        for (Vehicle vehicle : vehicles) {
            if (vehicle != null && targetId.equals(vehicle.getId())) {
                return true;
            }
        }
        return false;
    }

    /** Recalculates the indicators; resolved incidents are not active, so they are left out. */
    private void refreshIndicators() {
        LinkedList<Incident> active = new LinkedList<>();
        for (Incident incident : incidents) {
            if (incident != null && incident.getStatus() != IncidentStatus.RESOLVED) {
                active.addLast(incident);
            }
        }
        try {
            indicatorService.refresh(active, vehicles, score);
        } catch (InvalidIndicatorDataException e) {
            // invalid data (e.g. a null vehicle): the previous indicators are kept
        }
    }
}
