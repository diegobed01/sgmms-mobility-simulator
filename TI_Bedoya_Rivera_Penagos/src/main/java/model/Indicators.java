package model;

/**
 * Snapshot of the indicators shown in the Monitoring Center (RF-13). Immutable.
 */
public class Indicators {

    private final int totalIncidents;
    private final int accidents;
    private final int robberies;
    private final int fires;
    private final int availableVehicles;
    private final int score;

    public Indicators(int totalIncidents, int accidents, int robberies, int fires,
                      int availableVehicles, int score) {
        this.totalIncidents = totalIncidents;
        this.accidents = accidents;
        this.robberies = robberies;
        this.fires = fires;
        this.availableVehicles = availableVehicles;
        this.score = score;
    }

    public int getTotalIncidents() { return totalIncidents; }
    public int getAccidents() { return accidents; }
    public int getRobberies() { return robberies; }
    public int getFires() { return fires; }
    public int getAvailableVehicles() { return availableVehicles; }
    public int getScore() { return score; }
}
