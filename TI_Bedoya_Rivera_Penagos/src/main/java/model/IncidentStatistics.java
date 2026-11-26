package model;

/**
 * Statistics of the incidents for the "Estadísticas" screen (APO II, Entrega 3). Immutable: it is built
 * by {@link StatisticsCalculator} in any thread and read by the view without locks.
 * <p>
 * The counters per type and per severity are arrays indexed by the {@code ordinal()} of the enum, so
 * adding a new type does not need a new field.
 * </p>
 */
public final class IncidentStatistics {

    private final int total;
    private final int pending;
    private final int inProgress;
    private final int resolved;
    private final int[] activeByType;
    private final int[] resolvedByType;
    private final int[] bySeverity;
    private final double averageResolutionSeconds;
    private final double[] averageResolutionByType;

    IncidentStatistics(int total, int pending, int inProgress, int resolved,
                       int[] activeByType, int[] resolvedByType, int[] bySeverity,
                       double averageResolutionSeconds, double[] averageResolutionByType) {
        this.total = total;
        this.pending = pending;
        this.inProgress = inProgress;
        this.resolved = resolved;
        this.activeByType = activeByType.clone();
        this.resolvedByType = resolvedByType.clone();
        this.bySeverity = bySeverity.clone();
        this.averageResolutionSeconds = averageResolutionSeconds;
        this.averageResolutionByType = averageResolutionByType.clone();
    }

    /** @return statistics with every counter in zero (no incidents yet). */
    public static IncidentStatistics empty() {
        return new IncidentStatistics(0, 0, 0, 0,
                new int[IncidentType.values().length], new int[IncidentType.values().length],
                new int[Severity.values().length], 0, new double[IncidentType.values().length]);
    }

    /** @return every incident registered, active or resolved. */
    public int getTotal() {
        return total;
    }

    public int getPending() {
        return pending;
    }

    public int getInProgress() {
        return inProgress;
    }

    public int getResolved() {
        return resolved;
    }

    /** @return incidents not resolved yet (pending + in progress). */
    public int getActive() {
        return pending + inProgress;
    }

    /** @return active incidents of that type. Time O(1). */
    public int getActive(IncidentType type) {
        return activeByType[type.ordinal()];
    }

    /** @return resolved incidents of that type. Time O(1). */
    public int getResolved(IncidentType type) {
        return resolvedByType[type.ordinal()];
    }

    /** @return incidents (active or resolved) of that severity. Time O(1). */
    public int getCount(Severity severity) {
        return bySeverity[severity.ordinal()];
    }

    /** @return fraction of the incidents that are resolved, between 0 and 1 (0 if there are none). */
    public double getResolutionRate() {
        return total == 0 ? 0 : (double) resolved / total;
    }

    /** @return average seconds of simulation between generation and resolution (0 if none is resolved). */
    public double getAverageResolutionSeconds() {
        return averageResolutionSeconds;
    }

    /** @return average resolution seconds of that type (0 if none of that type is resolved). */
    public double getAverageResolutionSeconds(IncidentType type) {
        return averageResolutionByType[type.ordinal()];
    }
}
