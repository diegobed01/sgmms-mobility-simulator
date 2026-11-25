package model;

import model.structures.LinkedList;

import java.io.Serializable;

/**
 * Everything needed to continue a simulation later (RF-16): score, cycle, the next incident ID, the
 * active incidents and the vehicles. It is saved and loaded by {@link PersistenceManager}.
 */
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

    /**
     * Indicators of this saved state, computed with the same rules as the Monitoring Center
     * (IndicatorService), so a loaded game shows the same numbers it had when it was saved.
     * <p>Time: O(i + v). Space: O(1).</p>
     *
     * @throws exceptions.InvalidIndicatorDataException if the lists are inconsistent (null elements,
     *                                                  resolved incidents among the active ones, negative score)
     */
    public Indicators getIndicators() {
        IndicatorService service = new IndicatorService();
        service.refresh(activeIncidents, vehicles, score);
        return service.getIndicators();
    }
}