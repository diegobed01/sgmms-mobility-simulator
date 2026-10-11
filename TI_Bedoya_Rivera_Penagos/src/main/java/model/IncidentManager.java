package model;

import model.structures.LinkedList;

public class IncidentManager {

    public IncidentManager() {
    }

    public Incident registerIncident(IncidentType type, Position position, Severity severity, String description) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
    public Incident updateIncident(String id, IncidentStatus newStatus, String vehicleId, Integer resolutionTime) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public LinkedList<Incident> getActiveIncidents() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}