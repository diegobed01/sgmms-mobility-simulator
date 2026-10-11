package model;
import java.io.Serializable;

public class Vehicle implements Serializable{
    private static final long serialVersionUID = 1L;
    private final String id;
    private final VehicleType type;
    private final Position position;
    private VehicleStatus status = VehicleStatus.AVAILABLE;
    private String assignedIncidentId;

    public Vehicle(String id, VehicleType type, Position position) {
        this.id = id;
        this.type = type;
        this.position = position;
    }

    public String getId() { return id; }
    public VehicleType getType() { return type; }
    public Position getPosition() { return position; }
    public VehicleStatus getStatus() { return status; }
    public void setStatus(VehicleStatus status) { this.status = status; }
    public String getAssignedIncidentId() { return assignedIncidentId; }
    public void setAssignedIncidentId(String assignedIncidentId) { this.assignedIncidentId = assignedIncidentId; }
}