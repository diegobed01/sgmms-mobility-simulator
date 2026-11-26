package model;

import exceptions.InvalidScoreException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-14 - Calculate the operator score.
 * Method under test: ScoreCalculator.calculateScore(Incident resolved, Operator operator).
 *
 * Rules: base points HIGH 100, MEDIUM 70, LOW 40. Bonus of +20 if the attention duration
 * (resolutionTime - generationTime, N1) is within the maximum time: HIGH 60 s, MEDIUM 120 s, LOW 180 s.
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new ScoreCalculator()
 *  - calculateScore(...) returns a ScoreResult with getPoints(), isBonusApplied() and getUpdatedScore().
 *  - new Operator(Position) with getScore() and setScore(int)   (see newOperator helper).
 *  - Incident has setGenerationTime(int), setResolutionTime(int) and setStatus(IncidentStatus).
 *  - InvalidScoreException is unchecked (extends RuntimeException).
 */
class ScoreCalculatorTest {

    private ScoreCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new ScoreCalculator();
    }

    // ---------- Helpers ----------

    private Operator newOperator(int score) {
        CityMap map = new CityMap(new int[][]{{0}});
        Operator operator = new Operator(map, new Position(0, 0));
        operator.addScore(score);
        return operator;
    }

    private Incident newIncident(String id, Severity severity, IncidentStatus status, int generationTime, int resolutionTime) {
        Incident incident = new Incident(id, IncidentType.ROBBERY, new Position(1, 1), severity,
                "Test incident " + id, generationTime, java.time.LocalDateTime.now());
        incident.setResolutionTime(resolutionTime);
        incident.setStatus(status);
        return incident;
    }

    private Incident resolved(String id, Severity severity, int generationTime, int resolutionTime) {
        return newIncident(id, severity, IncidentStatus.RESOLVED, generationTime, resolutionTime);
    }

    // ---------- Test cases ----------

    @Test
    void calculateScore_highWithinTime_returns120PointsWithBonus() {
        // Arrange: HIGH, duration 50 s; operator with score 30
        Incident incident = resolved("INC-1", Severity.HIGH, 0, 50);
        Operator operator = newOperator(30);

        // Act
        ScoreResult result = calculator.calculateScore(incident, operator);

        // Assert
        assertEquals(120, result.getPoints());
        assertTrue(result.isBonusApplied());
        assertEquals(150, result.getUpdatedScore());
        assertEquals(150, operator.getScore());
    }

    @Test
    void calculateScore_highExactlyAtMaxTime_keepsBonus() {
        // Arrange: HIGH, duration exactly 60 s
        Incident incident = resolved("INC-1", Severity.HIGH, 0, 60);
        Operator operator = newOperator(0);

        // Act
        ScoreResult result = calculator.calculateScore(incident, operator);

        // Assert
        assertEquals(120, result.getPoints());
        assertTrue(result.isBonusApplied());
    }

    @Test
    void calculateScore_highOutsideTime_returns100PointsWithoutBonus() {
        // Arrange: HIGH, duration 61 s
        Incident incident = resolved("INC-1", Severity.HIGH, 0, 61);
        Operator operator = newOperator(0);

        // Act
        ScoreResult result = calculator.calculateScore(incident, operator);

        // Assert
        assertEquals(100, result.getPoints());
        assertFalse(result.isBonusApplied());
    }

    @Test
    void calculateScore_bonusDependsOnDurationNotOnResolutionInstant() {
        // Arrange: generationTime 100, resolutionTime 150 -> duration 50 s (resolutionTime itself exceeds 60)
        Incident incident = resolved("INC-1", Severity.HIGH, 100, 150);
        Operator operator = newOperator(0);

        // Act
        ScoreResult result = calculator.calculateScore(incident, operator);

        // Assert
        assertEquals(120, result.getPoints());
        assertTrue(result.isBonusApplied());
    }

    @Test
    void calculateScore_mediumWithinAndOutsideTime() {
        // Arrange: two MEDIUM incidents, durations 100 s and 121 s
        Incident within = resolved("INC-1", Severity.MEDIUM, 0, 100);
        Incident outside = resolved("INC-2", Severity.MEDIUM, 0, 121);
        Operator operator = newOperator(0);

        // Act
        ScoreResult withinResult = calculator.calculateScore(within, operator);
        ScoreResult outsideResult = calculator.calculateScore(outside, operator);

        // Assert
        assertEquals(90, withinResult.getPoints());
        assertTrue(withinResult.isBonusApplied());
        assertEquals(70, outsideResult.getPoints());
        assertFalse(outsideResult.isBonusApplied());
    }

    @Test
    void calculateScore_lowWithinAndOutsideTime() {
        // Arrange: two LOW incidents, durations 180 s and 181 s
        Incident within = resolved("INC-1", Severity.LOW, 0, 180);
        Incident outside = resolved("INC-2", Severity.LOW, 0, 181);
        Operator operator = newOperator(0);

        // Act
        ScoreResult withinResult = calculator.calculateScore(within, operator);
        ScoreResult outsideResult = calculator.calculateScore(outside, operator);

        // Assert
        assertEquals(60, withinResult.getPoints());
        assertTrue(withinResult.isBonusApplied());
        assertEquals(40, outsideResult.getPoints());
        assertFalse(outsideResult.isBonusApplied());
    }

    @Test
    void calculateScore_unresolvedIncident_throwsAndKeepsScore() {
        // Arrange: HIGH incident still IN_PROGRESS; operator with score 30
        Incident incident = newIncident("INC-1", Severity.HIGH, IncidentStatus.IN_PROGRESS, 0, 0);
        Operator operator = newOperator(30);

        // Act + Assert
        assertThrows(InvalidScoreException.class, () -> calculator.calculateScore(incident, operator));
        assertEquals(30, operator.getScore());
    }

    @Test
    void calculateScore_alreadyScoredIncident_doesNotAddPointsTwice() {
        // Arrange: HIGH, duration 50 s, scored once (score becomes 120)
        Incident incident = resolved("INC-1", Severity.HIGH, 0, 50);
        Operator operator = newOperator(0);
        calculator.calculateScore(incident, operator);
        assertEquals(120, operator.getScore());

        // Act + Assert: second time is rejected and the score is unchanged
        assertThrows(InvalidScoreException.class, () -> calculator.calculateScore(incident, operator));
        assertEquals(120, operator.getScore());
    }

    @Test
    void calculateScore_inconsistentTimes_throwsAndKeepsScore() {
        // Arrange: RESOLVED with generationTime 100 and resolutionTime 40
        Incident incident = resolved("INC-1", Severity.HIGH, 100, 40);
        Operator operator = newOperator(30);

        // Act + Assert
        assertThrows(InvalidScoreException.class, () -> calculator.calculateScore(incident, operator));
        assertEquals(30, operator.getScore());
    }

    @Test
    void calculateScore_nullIncident_throwsAndKeepsScore() {
        // Arrange
        Operator operator = newOperator(30);

        // Act + Assert
        assertThrows(InvalidScoreException.class, () -> calculator.calculateScore(null, operator));
        assertEquals(30, operator.getScore());
    }
}
