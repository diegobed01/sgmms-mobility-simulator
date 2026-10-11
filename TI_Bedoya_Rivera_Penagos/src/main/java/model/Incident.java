package model;

import java.io.Serializable;


public class Incident implements Serializable{
    private static final long serialVersionUID = 1L;
    private final String id;
    private final IncidentType type;
    private final Position position;
    private final Severity severity;
    private final String description;
    private IncidentStatus status = IncidentStatus.PENDING;
    private String assignedVehicleId;
    private int generationTime = 0;
    private int resolutionTime = -1; // -1 = undefined

    public Incident(String id, IncidentType type, Position position, Severity severity, String description) {
        this.id = id;
        this.type = type;
        this.position = position;
        this.severity = severity;
        this.description = description;
}
    public String getId() { return id; }
    public IncidentType getType() { return type; }
    public Position getPosition() { return position; }
    public Severity getSeverity() { return severity; }
    public String getDescription() { return description; }
    public IncidentStatus getStatus() { return status; }
    public void setStatus(IncidentStatus status) { this.status = status; }
    public String getAssignedVehicleId() { return assignedVehicleId; }
    public void setAssignedVehicleId(String assignedVehicleId) { this.assignedVehicleId = assignedVehicleId; }
    public int getGenerationTime() { return generationTime; }
    public void setGenerationTime(int generationTime) { this.generationTime = generationTime; }
    public int getResolutionTime() { return resolutionTime; }
    public void setResolutionTime(int resolutionTime) { this.resolutionTime = resolutionTime; }
}

