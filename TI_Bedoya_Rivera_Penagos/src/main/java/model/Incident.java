package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

public class Incident implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final IncidentType type;
    private final int x;
    private final int y;
    private final Severity severity;
    private final String description;
    private final LocalDateTime generatedAt;
    private IncidentStatus status;
    private String assignedVehicleId;
    private LocalDateTime resolvedAt;

    public Incident(String id, IncidentType type, int x, int y, Severity severity, String description,
                    LocalDateTime generatedAt) {
        this.id = id;
        this.type = type;
        this.x = x;
        this.y = y;
        this.severity = severity;
        this.description = description;
        this.generatedAt = generatedAt;
        this.status = IncidentStatus.PENDING;
    }

    public String getId() {
        return id;
    }

    public IncidentType getType() {
        return type;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Severity getSeverity() {
        return severity;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
    }

    public String getAssignedVehicleId() {
        return assignedVehicleId;
    }

    public void setAssignedVehicleId(String assignedVehicleId) {
        this.assignedVehicleId = assignedVehicleId;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Incident)) {
            return false;
        }
        Incident incident = (Incident) o;
        return Objects.equals(id, incident.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
