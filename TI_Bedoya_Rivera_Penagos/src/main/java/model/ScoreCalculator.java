package model;

import exceptions.InvalidScoreException;

/**
 * Calculates the operator score (RF-14).
 * Base points: HIGH 100, MEDIUM 70, LOW 40. Bonus of 20 points if the attention duration
 * (resolutionTime - generationTime, N1) is at most 60 s (HIGH), 120 s (MEDIUM) or 180 s (LOW).
 */
public class ScoreCalculator {

    static final int BONUS_POINTS = 20;

    public ScoreCalculator() {
    }

    /**
     * Scores a resolved incident and adds the points to the operator. An incident can be scored only once.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @throws InvalidScoreException if the incident or operator is null, the incident is not RESOLVED,
     *                               its times are missing or inconsistent, or it was already scored.
     *                               The operator score is not modified in those cases.
     */
    public ScoreResult calculateScore(Incident resolved, Operator operator) throws InvalidScoreException {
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
        int duration = resolutionTime - resolved.getGenerationTime();
        boolean bonus = duration <= maxTime(resolved.getSeverity());
        int points = basePoints(resolved.getSeverity()) + (bonus ? BONUS_POINTS : 0);
        operator.addScore(points);
        resolved.markScored();
        return new ScoreResult(points, bonus, operator.getScore());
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
