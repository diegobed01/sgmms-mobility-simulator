package model;

import model.structures.LinkedList;

/**
 * Whole SGMMS model working together (system facade). Not implemented yet.
 */
public class SimulationSystem {

    public SimulationSystem(SimulationConfig config) {
    }

    public static SimulationSystem fromFiles(String mapPath, String routesPath, String vehiclesPath) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Incident reportIncident(IncidentType type, Position location, Severity severity, String description) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Incident dispatchNext() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean assign(String vehicleId, String incidentId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void tick() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public ScoreResult resolve(String incidentId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public ScoreResult getLastScore() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void blockRoad(Position a, Position b) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void unblockRoad(Position a, Position b) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public LinkedList<Incident> getIsolatedIncidents() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Indicators refreshIndicators() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Indicators getIndicators() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public CityMap getMap() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public RoadNetworkAnalyzer getNetwork() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public VehicleManager getVehicleManager() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public IncidentManager getIncidentManager() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public DispatchManager getDispatchManager() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public EmergencyCorridorService getCorridorService() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Operator getOperator() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public SimulationClock getClock() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public SimulationEventQueue getEvents() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
