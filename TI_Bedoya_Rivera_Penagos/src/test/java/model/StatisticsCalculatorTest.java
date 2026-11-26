package model;

import exceptions.InvalidIndicatorDataException;
import model.structures.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * APO II Entrega 3 - StatisticsCalculator: los números que muestra la pantalla "Estadísticas".
 */
class StatisticsCalculatorTest {

    private StatisticsCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new StatisticsCalculator();
    }

    private static Incident incident(String id, IncidentType type, Severity severity, int generatedAt) {
        return new Incident(id, type, new Position(0, 0), severity, "prueba", generatedAt, LocalDateTime.now());
    }

    private static Incident resolved(String id, IncidentType type, Severity severity, int generatedAt, int resolvedAt) {
        Incident incident = incident(id, type, severity, generatedAt);
        incident.setStatus(IncidentStatus.RESOLVED);
        incident.setResolutionTime(resolvedAt);
        return incident;
    }

    private static LinkedList<Incident> listOf(Incident... incidents) {
        LinkedList<Incident> list = new LinkedList<>();
        for (Incident incident : incidents) {
            list.addLast(incident);
        }
        return list;
    }

    @Test
    void calculate_emptyList_everythingIsZero() {
        // Act
        IncidentStatistics stats = calculator.calculate(new LinkedList<>());

        // Assert
        assertEquals(0, stats.getTotal());
        assertEquals(0, stats.getActive());
        assertEquals(0.0, stats.getResolutionRate());
        assertEquals(0.0, stats.getAverageResolutionSeconds());
    }

    @Test
    void calculate_mixedIncidents_countsByStatusAndType() {
        // Arrange
        Incident inProgress = incident("INC-2", IncidentType.FIRE, Severity.HIGH, 0);
        inProgress.setStatus(IncidentStatus.IN_PROGRESS);
        LinkedList<Incident> list = listOf(
                incident("INC-1", IncidentType.ACCIDENT, Severity.LOW, 0),
                inProgress,
                resolved("INC-3", IncidentType.ACCIDENT, Severity.MEDIUM, 10, 70),
                resolved("INC-4", IncidentType.ROBBERY, Severity.HIGH, 0, 30));

        // Act
        IncidentStatistics stats = calculator.calculate(list);

        // Assert
        assertEquals(4, stats.getTotal());
        assertEquals(1, stats.getPending());
        assertEquals(1, stats.getInProgress());
        assertEquals(2, stats.getResolved());
        assertEquals(1, stats.getActive(IncidentType.ACCIDENT));
        assertEquals(1, stats.getResolved(IncidentType.ACCIDENT));
        assertEquals(1, stats.getActive(IncidentType.FIRE));
        assertEquals(1, stats.getResolved(IncidentType.ROBBERY));
        assertEquals(0, stats.getActive(IncidentType.ROBBERY));
    }

    @Test
    void calculate_resolvedIncidents_averageAndRateAreCorrect() {
        // Arrange: resolution times 60 s and 30 s; 2 of 4 resolved
        LinkedList<Incident> list = listOf(
                resolved("INC-1", IncidentType.ACCIDENT, Severity.MEDIUM, 10, 70),
                resolved("INC-2", IncidentType.ROBBERY, Severity.HIGH, 0, 30),
                incident("INC-3", IncidentType.FIRE, Severity.LOW, 5),
                incident("INC-4", IncidentType.FIRE, Severity.LOW, 6));

        // Act
        IncidentStatistics stats = calculator.calculate(list);

        // Assert
        assertEquals(45.0, stats.getAverageResolutionSeconds(), 1e-9);
        assertEquals(60.0, stats.getAverageResolutionSeconds(IncidentType.ACCIDENT), 1e-9);
        assertEquals(30.0, stats.getAverageResolutionSeconds(IncidentType.ROBBERY), 1e-9);
        assertEquals(0.0, stats.getAverageResolutionSeconds(IncidentType.FIRE), 1e-9);
        assertEquals(0.5, stats.getResolutionRate(), 1e-9);
    }

    @Test
    void calculate_bySeverity_includesActiveAndResolved() {
        // Arrange
        LinkedList<Incident> list = listOf(
                incident("INC-1", IncidentType.ACCIDENT, Severity.HIGH, 0),
                resolved("INC-2", IncidentType.FIRE, Severity.HIGH, 0, 5),
                incident("INC-3", IncidentType.ROBBERY, Severity.LOW, 0));

        // Act
        IncidentStatistics stats = calculator.calculate(list);

        // Assert
        assertEquals(2, stats.getCount(Severity.HIGH));
        assertEquals(0, stats.getCount(Severity.MEDIUM));
        assertEquals(1, stats.getCount(Severity.LOW));
    }

    @Test
    void calculate_nullList_throwsInvalidIndicatorData() {
        // Act + Assert
        assertThrows(InvalidIndicatorDataException.class, () -> calculator.calculate(null));
    }

    @Test
    void calculate_resolvedWithoutResolutionTime_throwsWithClearMessage() {
        // Arrange
        Incident broken = incident("INC-9", IncidentType.FIRE, Severity.HIGH, 0);
        broken.setStatus(IncidentStatus.RESOLVED);

        // Act
        InvalidIndicatorDataException e = assertThrows(InvalidIndicatorDataException.class,
                () -> calculator.calculate(listOf(broken)));

        // Assert
        assertTrue(e.getMessage().contains("INC-9"));
    }

    @Test
    void calculate_listWithNullElement_throwsInvalidIndicatorData() {
        // Arrange
        LinkedList<Incident> list = new LinkedList<>();
        list.addLast(null);

        // Act + Assert
        assertThrows(InvalidIndicatorDataException.class, () -> calculator.calculate(list));
    }
}
