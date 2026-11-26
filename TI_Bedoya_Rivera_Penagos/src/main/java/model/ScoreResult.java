package model;

/**
 * Result of scoring one resolved incident (RF-14). Immutable.
 */
public class ScoreResult {

    private final int points;
    private final boolean bonusApplied;
    private final int updatedScore;
    private final boolean routingBonusApplied;
    private final boolean resourcePenaltyApplied;

    /**
     * Creates the immutable result of scoring one incident without the routing part (RF-14).
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @param points       points earned for the incident (base + bonus)
     * @param bonusApplied true if the speed bonus was added
     * @param updatedScore operator score after adding the points
     */
    public ScoreResult(int points, boolean bonusApplied, int updatedScore) {
        this(points, bonusApplied, updatedScore, false, false);
    }

    /**
     * Result with the routing part of the formula (CyED RF35).
     * <p>Time: O(1). Space: O(1).</p>
     */
    public ScoreResult(int points, boolean bonusApplied, int updatedScore,
                       boolean routingBonusApplied, boolean resourcePenaltyApplied) {
        this.points = points;
        this.bonusApplied = bonusApplied;
        this.updatedScore = updatedScore;
        this.routingBonusApplied = routingBonusApplied;
        this.resourcePenaltyApplied = resourcePenaltyApplied;
    }

    /** @return the points earned for the incident (base + bonus). */
    public int getPoints() { return points; }

    /** @return true if the incident was attended within the maximum time for its severity. */
    public boolean isBonusApplied() { return bonusApplied; }

    /** @return the operator score after adding the points. */
    public int getUpdatedScore() { return updatedScore; }

    /** @return true if the dispatched vehicle had the minimum route cost (CyED RF35). */
    public boolean isRoutingBonusApplied() { return routingBonusApplied; }

    /** @return true if the route cost was significantly above the optimum (CyED RF35). */
    public boolean isResourcePenaltyApplied() { return resourcePenaltyApplied; }
}
