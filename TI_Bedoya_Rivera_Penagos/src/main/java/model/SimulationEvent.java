package model;

public class SimulationEvent {
    private final EventType type;
    private final int time;
    private final String targetId;

    public SimulationEvent(EventType type, int time, String targetId) {
        this.type = type;
        this.time = time;
        this.targetId = targetId;
    }

    public EventType getType() { return type; }
    public int getTime() { return time; }
    public String getTargetId() { return targetId; }
}