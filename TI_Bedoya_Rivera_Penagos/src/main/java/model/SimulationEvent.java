package model;

import java.io.Serializable;

/**
 * Event produced by the simulation (RF18). They are enqueued in a {@link SimulationEventQueue} (RF24)
 * that the GUI consumes to refresh the indicators, or registered in the {@link EventManager}
 * (RF18), which processes them in order of occurrence.
 * <p>
 * Two forms exist: the one built by the managers ({@code type, message, time}) and the one that
 * references the incident or vehicle the event is about ({@code type, time, targetId}).
 * The constructors do NOT validate: {@link EventManager#registerEvent(SimulationEvent)} does.
 * </p>
 */
public class SimulationEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private final EventType type;
    private final String message;
    private final int time;
    private final String targetId;

    /**
     * @param time simulation second when the action happened
     */
    public SimulationEvent(EventType type, String message, int time) {
        this.type = type;
        this.message = message;
        this.time = time;
        this.targetId = null;
    }

    /**
     * Event that references an existing incident or vehicle.
     *
     * @param time     simulation second when the action happened
     * @param targetId ID of the incident or vehicle the event refers to
     */
    public SimulationEvent(EventType type, int time, String targetId) {
        this.type = type;
        this.message = "Evento sobre " + targetId;
        this.time = time;
        this.targetId = targetId;
    }

    public EventType getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }

    public int getTime() {
        return time;
    }

    /** @return the ID of the incident or vehicle the event refers to, or null if it does not reference one. */
    public String getTargetId() {
        return targetId;
    }

    @Override
    public String toString() {
        return "[" + time + " s] " + type + ": " + message;
    }
}
