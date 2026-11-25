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

    /** @return percentage of zones reachable from the Monitoring Center (CyED RF30). Not implemented yet. */
    public double getCoveragePercentage() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** @return average response time to the reachable active incidents (CyED RF33a). Not implemented yet. */
    public double getAverageResponseTime() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** @return active incidents that cannot be reached from the Monitoring Center. Not implemented yet. */
    public int getUnreachableIncidents() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
