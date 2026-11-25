package model;

import exceptions.InvalidScoreException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import model.structures.LinkedList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CyED RF35: graph-based game strategy. The score formula of RF-14 is extended with the routing decision
 * recorded when the vehicle was dispatched ({@link DispatchRecord}):
 * <ul>
 *   <li>time bonus (+20) only if max(real attention time, estimated attention time) is within the
 *       maximum time of the severity; the estimate is the wait until dispatch plus the Dijkstra cost
 *       of the route (RF32);</li>
 *   <li>routing bonus (+{@link ScoreCalculator#ROUTING_BONUS}) if the dispatched vehicle had the minimum
 *       cost;</li>
 *   <li>resource penalty (-{@link ScoreCalculator#RESOURCE_PENALTY}) if its cost is more than
 *       {@link DispatchRecord#WASTE_RATIO} times the Floyd-Warshall optimum.</li>
 * </ul>
 */
class ScoreRoutingTest {

    private ScoreCalculator calculator;
    private Operator operator;

    @BeforeEach
    void setUp() {
        calculator = new ScoreCalculator();
        operator = new Operator(new CityMap(new int[][]{{0}}), new Position(0, 0));
    }

    /** HIGH incident generated at 0 and resolved at 30 s (within the 60 s of HIGH). */
    private Incident resolvedHigh(String id) {
        Incident incident = new Incident(id, IncidentType.ACCIDENT, new Position(1, 1), Severity.HIGH,
                "prueba", 0, java.time.LocalDateTime.now());
        incident.setResolutionTime(30);
        incident.setStatus(IncidentStatus.RESOLVED);
        return incident;
    }

    private DispatchRecord record(String incidentId, double cost, double optimal, int assignedAt) {
        return new DispatchRecord(incidentId, "AMB-01", new LinkedList<>(), cost, optimal, 0, assignedAt);
    }

    @Test
    void optimalVehicle_addsRoutingBonus() {
        ScoreResult result = calculator.calculateScore(resolvedHigh("I1"), operator, record("I1", 4, 4, 0));

        assertEquals(100 + 20 + ScoreCalculator.ROUTING_BONUS, result.getPoints());
        assertTrue(result.isBonusApplied());
        assertTrue(result.isRoutingBonusApplied());
        assertFalse(result.isResourcePenaltyApplied());
        assertEquals(result.getPoints(), operator.getScore());
    }

    @Test
    void wastefulVehicle_appliesResourcePenalty() {
        ScoreResult result = calculator.calculateScore(resolvedHigh("I1"), operator, record("I1", 10, 4, 0));

        assertEquals(100 + 20 - ScoreCalculator.RESOURCE_PENALTY, result.getPoints());
        assertFalse(result.isRoutingBonusApplied());
        assertTrue(result.isResourcePenaltyApplied());
    }

    @Test
    void slightlyWorseVehicle_neitherBonusNorPenalty() {
        ScoreResult result = calculator.calculateScore(resolvedHigh("I1"), operator, record("I1", 5, 4, 0));

        assertEquals(120, result.getPoints());
        assertFalse(result.isRoutingBonusApplied());
        assertFalse(result.isResourcePenaltyApplied());
    }

    @Test
    void costExactlyAtWasteRatio_isNotPenalized() {
        // limit: 6 = 1.5 x 4, the penalty needs a cost strictly above the ratio
        ScoreResult result = calculator.calculateScore(resolvedHigh("I1"), operator, record("I1", 6, 4, 0));

        assertFalse(result.isResourcePenaltyApplied());
        assertEquals(120, result.getPoints());
    }

    @Test
    void estimatedAttentionTimeOverMaximum_losesTimeBonus() {
        // real duration 30 s, but dispatched at 50 s with a route of cost 20: estimate 70 s > 60 s
        ScoreResult result = calculator.calculateScore(resolvedHigh("I1"), operator, record("I1", 20, 20, 50));

        assertFalse(result.isBonusApplied());
        assertTrue(result.isRoutingBonusApplied());
        assertEquals(100 + ScoreCalculator.ROUTING_BONUS, result.getPoints());
    }

    @Test
    void nullRecord_behavesLikeTheBasicFormula() {
        ScoreResult result = calculator.calculateScore(resolvedHigh("I1"), operator, null);

        assertEquals(120, result.getPoints());
        assertFalse(result.isRoutingBonusApplied());
        assertFalse(result.isResourcePenaltyApplied());
    }

    @Test
    void recordOfAnotherIncident_throwsAndKeepsScore() {
        Incident incident = resolvedHigh("I1");

        assertThrows(InvalidScoreException.class,
                () -> calculator.calculateScore(incident, operator, record("I2", 4, 4, 0)));
        assertEquals(0, operator.getScore());
        assertFalse(incident.isScored());
    }

    @Test
    void dispatchRecord_invalidCosts_areRejected() {
        assertThrows(IllegalArgumentException.class, () -> record("I1", -1, 4, 0));
        assertThrows(IllegalArgumentException.class, () -> record("I1", Double.POSITIVE_INFINITY, 4, 0));
        assertThrows(IllegalArgumentException.class, () -> record(null, 4, 4, 0));
    }

    @Test
    void dispatchRecord_zeroOptimum_vehicleAlreadyThere() {
        // limit: the vehicle is on the incident cell, cost 0 = optimum 0
        DispatchRecord here = record("I1", 0, 0, 0);

        assertTrue(here.isOptimal());
        assertFalse(here.isWasteful());
    }
}
