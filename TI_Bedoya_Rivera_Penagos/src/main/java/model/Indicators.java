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
    private final double coveragePercentage;
    private final double averageResponseTime;
    private final int unreachableIncidents;

    /**
     * Creates an immutable snapshot of the basic indicators (RF-13); the graph indicators stay in 0. Values are
     * stored as given; the validation is done by {@link IndicatorService}.
     * <p>Time: O(1). Space: O(1).</p>
     */
    public Indicators(int totalIncidents, int accidents, int robberies, int fires,
                      int availableVehicles, int score) {
        this.totalIncidents = totalIncidents;
        this.accidents = accidents;
        this.robberies = robberies;
        this.fires = fires;
        this.availableVehicles = availableVehicles;
        this.score = score;
        this.coveragePercentage = 0;
        this.averageResponseTime = 0;
        this.unreachableIncidents = 0;
    }

    /**
     * Indicators including the ones computed on the city graph (CyED RF30 and RF33a).
     * <p>Time: O(1). Space: O(1).</p>
     */
    public Indicators(int totalIncidents, int accidents, int robberies, int fires, int availableVehicles,
                      int score, double coveragePercentage, double averageResponseTime, int unreachableIncidents) {
        this.totalIncidents = totalIncidents;
        this.accidents = accidents;
        this.robberies = robberies;
        this.fires = fires;
        this.availableVehicles = availableVehicles;
        this.score = score;
        this.coveragePercentage = coveragePercentage;
        this.averageResponseTime = averageResponseTime;
        this.unreachableIncidents = unreachableIncidents;
    }

    /* Getters: O(1) time and space. */
    public int getTotalIncidents() { return totalIncidents; }
    public int getAccidents() { return accidents; }
    public int getRobberies() { return robberies; }
    public int getFires() { return fires; }
    public int getAvailableVehicles() { return availableVehicles; }
    public int getScore() { return score; }

    /** @return percentage (0-100) of zones reachable from the Monitoring Center (CyED RF30); 0 without graph. */
    public double getCoveragePercentage() { return coveragePercentage; }

    /** @return average estimated response time to the reachable active incidents (CyED RF33a); 0 if none. */
    public double getAverageResponseTime() { return averageResponseTime; }

    /** @return active incidents that cannot be reached from the Monitoring Center. */
    public int getUnreachableIncidents() { return unreachableIncidents; }
}
