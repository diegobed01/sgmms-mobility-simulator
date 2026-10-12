package model;

import model.structures.LinkedList;

import java.io.Serializable;

public class SimulationState implements Serializable {
    private static final long serialVersionUID = 1L;

    private int score;
    private int cycle;
    private int nextIdCounter;
    private LinkedList<Incident> activeIncidents = new LinkedList<>();
    private LinkedList<Vehicle> vehicles = new LinkedList<>();

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getCycle() { return cycle; }
    public void setCycle(int cycle) { this.cycle = cycle; }
    public int getNextIdCounter() { return nextIdCounter; }
    public void setNextIdCounter(int nextIdCounter) { this.nextIdCounter = nextIdCounter; }
    public LinkedList<Incident> getActiveIncidents() { return activeIncidents; }
    public void setActiveIncidents(LinkedList<Incident> activeIncidents) { this.activeIncidents = activeIncidents; }
    public LinkedList<Vehicle> getVehicles() { return vehicles; }
    public void setVehicles(LinkedList<Vehicle> vehicles) { this.vehicles = vehicles; }

    public Indicators getIndicators() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}