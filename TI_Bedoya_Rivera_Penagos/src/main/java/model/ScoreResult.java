package model;

/**
 * Result of scoring one resolved incident (RF-14). Immutable.
 */
public class ScoreResult {

    private final int points;
    private final boolean bonusApplied;
    private final int updatedScore;

    public ScoreResult(int points, boolean bonusApplied, int updatedScore) {
        this.points = points;
        this.bonusApplied = bonusApplied;
        this.updatedScore = updatedScore;
    }

    /** @return the points earned for the incident (base + bonus). */
    public int getPoints() { return points; }

    /** @return true if the incident was attended within the maximum time for its severity. */
    public boolean isBonusApplied() { return bonusApplied; }

    /** @return the operator score after adding the points. */
    public int getUpdatedScore() { return updatedScore; }

    /** @return true if the routing bonus was applied (CyED RF35). Not implemented yet. */
    public boolean isRoutingBonusApplied() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** @return true if the resource penalty was applied (CyED RF35). Not implemented yet. */
    public boolean isResourcePenaltyApplied() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
