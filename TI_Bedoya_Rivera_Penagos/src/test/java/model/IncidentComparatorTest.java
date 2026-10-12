package model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** RF-5: cases of the unit test design document (negative = first has more priority). */
class IncidentComparatorTest {

    private IncidentComparator comparator;

    @BeforeEach
    void setUp() {
        comparator = new IncidentComparator();
    }

    private Incident incident(String id, Severity s, int generationTime, LocalDateTime generatedAt) {
        return new Incident(id, IncidentType.ACCIDENT, new Position(0, 0), s, "test", generationTime, generatedAt);
    }

    private Incident incident(String id, Severity s, int generationTime) {
        return incident(id, s, generationTime, LocalDateTime.of(2026, 10, 1, 10, 0));
    }

    @Test
    void highPrecedesLow() {
        assertTrue(comparator.compare(incident("A", Severity.HIGH, 0), incident("B", Severity.LOW, 0)) < 0);
    }

    @Test
    void mediumIsBetweenHighAndLow() {
        Incident a = incident("A", Severity.HIGH, 0);
        Incident b = incident("B", Severity.MEDIUM, 0);
        Incident c = incident("C", Severity.LOW, 0);
        assertTrue(comparator.compare(b, c) < 0);
        assertTrue(comparator.compare(b, a) > 0);
    }

    @Test
    void sameSeveritySmallerGenerationTimeFirst() {
        Incident a = incident("A", Severity.HIGH, 10);
        Incident b = incident("B", Severity.HIGH, 300);
        assertTrue(comparator.compare(a, b) < 0);
        assertTrue(comparator.compare(b, a) > 0);
    }

    @Test
    void sameSeverityAndTimeReturnsZero() {
        assertEquals(0, comparator.compare(incident("A", Severity.MEDIUM, 40), incident("B", Severity.MEDIUM, 40)));
    }

    @Test
    void generatedAtDoesNotInfluence() {
        Incident a = incident("A", Severity.HIGH, 10, LocalDateTime.of(2026, 10, 1, 10, 5));
        Incident b = incident("B", Severity.HIGH, 20, LocalDateTime.of(2026, 10, 1, 10, 0));
        assertTrue(comparator.compare(a, b) < 0);
    }
}
