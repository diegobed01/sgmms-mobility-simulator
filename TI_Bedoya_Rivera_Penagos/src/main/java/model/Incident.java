package model;

import java.io.Serializable;

import java.time.LocalDateTime;

/**
 * An incident of the city. Its state can only be changed through the IncidentManager
 * (the setters are package-private), so nobody can skip the transition rules (N7).
 * generationTime and resolutionTime are absolute simulation seconds (N1);
 * generatedAt is only informative and never takes part in the priority comparison (N2).
 */
public class Incident implements Serializable {

    private static final long serialVersionUID = 1L;
    private final String id;
    private final IncidentType type;
    private final Position location;
    private final Severity severity;
    private final String description;
    private final int generationTime;
    private final LocalDateTime generatedAt;

    // volatile: the statistics screen reads incidents from another thread (see IncidentManager.updateIncident)
    private volatile IncidentStatus status = IncidentStatus.PENDING;
    private String assignedVehicleId;
    private volatile Integer resolutionTime; // null = not defined yet
    private boolean scored;

    public Incident(String id, IncidentType type, Position location, Severity severity,
                    String description, int generationTime, LocalDateTime generatedAt) {
        this.id = id;
        this.type = type;
        this.location = location;
        this.severity = severity;
        this.description = description;
        this.generationTime = generationTime;
        this.generatedAt = generatedAt;
    }

    public String getId() {
        return id;
    }

    public IncidentType getType() {
        return type;
    }

    public Position getLocation() {
        return location;
    }

    public Severity getSeverity() {
        return severity;
    }

    public String getDescription() {
        return description;
    }

    public int getGenerationTime() {
        return generationTime;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public String getAssignedVehicleId() {
        return assignedVehicleId;
    }

    /** @return the absolute resolution instant in seconds, or null if the incident is not resolved. */
    public Integer getResolutionTime() {
        return resolutionTime;
    }

    /** @return true if the operator already received points for this incident (RF-14). */
    public boolean isScored() {
        return scored;
    }

    void markScored() {
        this.scored = true;
    }

    void setStatus(IncidentStatus status) {
        this.status = status;
    }

    void setAssignedVehicleId(String assignedVehicleId) {
        this.assignedVehicleId = assignedVehicleId;
    }

    void setResolutionTime(Integer resolutionTime) {
        this.resolutionTime = resolutionTime;
    }

    @Override
    public String toString() {
        return id + " [" + type + ", " + severity + ", " + status + ", " + location + "]";
    }
}
