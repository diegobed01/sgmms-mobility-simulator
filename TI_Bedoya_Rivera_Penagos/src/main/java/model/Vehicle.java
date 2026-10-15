package model;
import java.io.Serializable;

import java.io.Serializable;

import model.structures.LinkedList;

/**
 * Attention vehicle. Only the fields needed by the accident detection (RF-4) are used for now;
 * RF-6 (VehicleManager) will add the life-cycle rules. State setters are package-private on purpose.
 * plannedRoute is the full planned path; the estimated arrival time at a cell is the number of steps
 * between the vehicle's current position and that cell inside the route.
 */
public class Vehicle implements Serializable {

    private static final long serialVersionUID = 1L;
    private final String id;
    private final VehicleType type;
    private Position position;
    private VehicleStatus status = VehicleStatus.AVAILABLE;
    private String assignedIncidentId;
    private LinkedList<Position> plannedRoute;

    public Vehicle(String id, VehicleType type, Position position) {
        this.id = id;
        this.type = type;
        this.position = position;
    }

    public String getId() {
        return id;
    }

    public VehicleType getType() {
        return type;
    }

    public Position getPosition() {
        return position;
    }

    public VehicleStatus getStatus() {
        return status;
    }

    public String getAssignedIncidentId() {
        return assignedIncidentId;
    }

    /** @return the planned route, or null if the vehicle has none. */
    public LinkedList<Position> getPlannedRoute() {
        return plannedRoute;
    }

    void setPosition(Position position) {
        this.position = position;
    }

    void setStatus(VehicleStatus status) {
        this.status = status;
    }

    void setAssignedIncidentId(String assignedIncidentId) {
        this.assignedIncidentId = assignedIncidentId;
    }

    void setPlannedRoute(LinkedList<Position> plannedRoute) {
        this.plannedRoute = plannedRoute;
    }

    @Override
    public String toString() {
        return id + " [" + type + ", " + status + ", " + position + "]";
    }
}