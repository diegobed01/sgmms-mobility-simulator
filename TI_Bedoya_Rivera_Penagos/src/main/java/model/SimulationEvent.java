package model;

import java.io.Serializable;

/**
 * Event produced by the simulation (RF18). They are enqueued in a {@link SimulationEventQueue} (RF24)
 * that the GUI consumes to refresh the indicators.
 */
public class SimulationEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private final EventType type;
    private final String message;
    private final int time;

    /**
     * @param time simulation second when the action happened
     */
    public SimulationEvent(EventType type, String message, int time) {
        this.type = type;
        this.message = message;
        this.time = time;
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

    @Override
    public String toString() {
        return "[" + time + " s] " + type + ": " + message;
    }
}