package model;

import model.structures.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-20 - Concurrent access to IncidentManager (shared resource: active incidents tree).
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new IncidentManager(); registerIncident(IncidentType, Position, Severity, String) returns the Incident;
 *    updateIncident(String id, IncidentStatus status, String vehicleId, Integer resolutionTime);
 *    getActiveIncidents() returns the project's own LinkedList<Incident> (PENDING and IN_PROGRESS only).
 *  - The manager keeps the same Incident objects it returns, so the test can mark them IN_PROGRESS.
 */
@Timeout(20)
class IncidentManagerConcurrencyTest {

    private IncidentManager manager;

    @BeforeEach
    void setUp() {
        manager = new IncidentManager();
    }

    private IncidentType typeFor(int i) {
        IncidentType[] types = IncidentType.values();
        return types[i % types.length];
    }

    private ConcurrentWorker registerer(int count, String prefix) {
        return new ConcurrentWorker(() -> {
            for (int i = 0; i < count; i++) {
                manager.registerIncident(typeFor(i), new Position(1, 1), Severity.MEDIUM, prefix + " incident " + i);
            }
        });
    }

    @Test
    void twoThreadsRegisteringIncidents_doNotLoseNorDuplicateData() throws Exception {
        // Arrange: two threads that register 100 valid incidents each
        ConcurrentWorker a = registerer(100, "A");
        ConcurrentWorker b = registerer(100, "B");

        // Act
        a.start();
        b.start();
        a.join();
        b.join();

        // Assert
        assertNull(a.getError());
        assertNull(b.getError());
        LinkedList<Incident> active = manager.getActiveIncidents();
        assertEquals(200, active.size());
        for (int i = 0; i < active.size(); i++) {
            for (int j = i + 1; j < active.size(); j++) {
                assertFalse(active.get(i).getId().equals(active.get(j).getId()), "duplicated ID");
            }
        }
    }

    @Test
    void oneThreadGeneratesWhileAnotherResolves_treeStaysConsistent() throws Exception {
        // Arrange: 50 incidents IN_PROGRESS, each with an assigned vehicle
        Incident[] originals = new Incident[50];
        for (int i = 0; i < originals.length; i++) {
            Incident incident = manager.registerIncident(typeFor(i), new Position(1, 1), Severity.HIGH, "Original " + i);
            incident.setAssignedVehicleId("VEH-" + i);
            incident.setStatus(IncidentStatus.IN_PROGRESS);
            originals[i] = incident;
        }
        ConcurrentWorker threadA = registerer(50, "New"); // registers 50 new incidents
        ConcurrentWorker threadB = new ConcurrentWorker(() -> {
            for (Incident original : originals) {
                manager.updateIncident(original.getId(), IncidentStatus.RESOLVED, null, 100);
            }
        });

        // Act
        threadA.start();
        threadB.start();
        threadA.join();
        threadB.join();

        // Assert
        assertNull(threadA.getError());
        assertNull(threadB.getError());
        LinkedList<Incident> active = manager.getActiveIncidents();
        assertEquals(50, active.size());

        IndicatorService indicatorService = new IndicatorService();
        indicatorService.refresh(active, new LinkedList<Vehicle>(), 0);
        Indicators indicators = indicatorService.getIndicators();
        assertEquals(50, indicators.getTotalIncidents());
        assertEquals(indicators.getAccidents() + indicators.getRobberies() + indicators.getFires(),
                indicators.getTotalIncidents());
    }
}
