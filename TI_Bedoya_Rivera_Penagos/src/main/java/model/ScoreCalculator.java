package model;

import exceptions.InvalidScoreException;

/**
 * Calculates the operator score (RF-14, extended by CyED RF35).
 * <p>Base points: HIGH 100, MEDIUM 70, LOW 40. Bonus of 20 points if the attention time is at most
 * 60 s (HIGH), 120 s (MEDIUM) or 180 s (LOW).</p>
 * <p>Graph-based strategy (RF35), when the dispatch has a {@link DispatchRecord}:</p>
 * <ul>
 *   <li>attention time = max(real duration, estimated attention time), where the estimate is the wait
 *       until dispatch plus the Dijkstra cost of the route (RF32): a far vehicle loses the time bonus;</li>
 *   <li>+{@link #ROUTING_BONUS} if the vehicle sent had the minimum route cost;</li>
 *   <li>-{@link #RESOURCE_PENALTY} if its cost is above {@link DispatchRecord#WASTE_RATIO} times the
 *       Floyd-Warshall optimum (resource penalty).</li>
 * </ul>
 * points = base + timeBonus + routingBonus - resourcePenalty (never below 0).
 */
public class ScoreCalculator {

    static final int BONUS_POINTS = 20;

    /** Points added when the dispatched vehicle had the minimum route cost (CyED RF35). */
    public static final int ROUTING_BONUS = 10;

    /** Points subtracted when the route cost is above WASTE_RATIO times the optimum (CyED RF35). */
    public static final int RESOURCE_PENALTY = 15;

    /** Creates a calculator. It keeps no state, so one instance can score every incident. Time O(1). */
    public ScoreCalculator() {
    }

    /**
     * Scores a resolved incident and adds the points to the operator. An incident can be scored only once.
     * <p>Time: best, average and worst O(1): a fixed number of comparisons and additions. Space: O(1).</p>
     *
     * @throws InvalidScoreException if the incident or operator is null, the incident is not RESOLVED,
     *                               its times are missing or inconsistent, or it was already scored.
     *                               The operator score is not modified in those cases.
     */
    public ScoreResult calculateScore(Incident resolved, Operator operator) throws InvalidScoreException {
        return calculateScore(resolved, operator, null);
    }

    /**
     * Scores a resolved incident taking the routing decision into account (CyED RF35). With a null
     * record it is the basic formula of RF-14.
     * <p>Time: best, average and worst O(1): the record already holds the Dijkstra cost and the
     * Floyd-Warshall optimum, so no graph algorithm runs here. Space: O(1).</p>
     *
     * @throws InvalidScoreException as {@link #calculateScore(Incident, Operator)}, or if the record belongs
     *                               to another incident. The operator score is not modified in those cases.
     */
    public ScoreResult calculateScore(Incident resolved, Operator operator, DispatchRecord dispatch)
            throws InvalidScoreException {
        if (resolved == null) {
            throw new InvalidScoreException("El incidente a puntuar no puede ser nulo.");
        }
        if (operator == null) {
            throw new InvalidScoreException("El operador no puede ser nulo.");
        }
        if (resolved.getStatus() != IncidentStatus.RESOLVED) {
            throw new InvalidScoreException("Solo se puede puntuar un incidente resuelto: " + resolved.getId() + ".");
        }
        if (resolved.isScored()) {
            throw new InvalidScoreException("El incidente " + resolved.getId() + " ya fue puntuado.");
        }
        Integer resolutionTime = resolved.getResolutionTime();
        if (resolutionTime == null || resolutionTime < resolved.getGenerationTime()) {
            throw new InvalidScoreException("Los tiempos del incidente " + resolved.getId() + " son inconsistentes.");
        }
        if (dispatch != null && !resolved.getId().equals(dispatch.getIncidentId())) {
            throw new InvalidScoreException("El registro de despacho de " + dispatch.getIncidentId()
                    + " no corresponde al incidente " + resolved.getId() + ".");
        }
        double attentionTime = resolutionTime - resolved.getGenerationTime();
        boolean routingBonus = false;
        boolean resourcePenalty = false;
        if (dispatch != null) {
            attentionTime = Math.max(attentionTime, dispatch.getEstimatedAttentionTime());
            routingBonus = dispatch.isOptimal();
            resourcePenalty = dispatch.isWasteful();
        }
        boolean bonus = attentionTime <= maxTime(resolved.getSeverity());
        int points = basePoints(resolved.getSeverity()) + (bonus ? BONUS_POINTS : 0)
                + (routingBonus ? ROUTING_BONUS : 0) - (resourcePenalty ? RESOURCE_PENALTY : 0);
        points = Math.max(0, points);
        operator.addScore(points);
        resolved.markScored();
        return new ScoreResult(points, bonus, operator.getScore(), routingBonus, resourcePenalty);
    }

    private int basePoints(Severity severity) {
        switch (severity) {
            case HIGH: return 100;
            case MEDIUM: return 70;
            default: return 40;
        }
    }

    /** Maximum attention time in simulation seconds. */
    private int maxTime(Severity severity) {
        switch (severity) {
            case HIGH: return 60;
            case MEDIUM: return 120;
            default: return 180;
        }
    }
}
