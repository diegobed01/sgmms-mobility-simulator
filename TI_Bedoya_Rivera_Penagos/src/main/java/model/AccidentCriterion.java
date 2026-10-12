package model;

/**
 * Criteria that justify an accident. Declared in precedence order (N3):
 * SAME_POSITION > CRITICAL_CONGESTION > RISKY_ROUTE_CROSSING.
 */
public enum AccidentCriterion {
    SAME_POSITION,
    CRITICAL_CONGESTION,
    RISKY_ROUTE_CROSSING
}
