package model;

import exceptions.InvalidEventException;
import model.structures.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-18 - Manage simulation events.
 * Methods under test:
 *  - EventManager.registerEvent(SimulationEvent)
 *  - EventManager.processNextEvent()
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new EventManager(LinkedList<Incident> incidents, LinkedList<Vehicle> vehicles): the incidents and
 *    vehicles that exist in the simulation; an event is valid only if the element it references exists.
 *  - new SimulationEvent(EventType type, int time, String targetId): time in simulation seconds,
 *    targetId is the ID of the incident or vehicle the event refers to. The constructor does NOT validate.
 *  - registerEvent(...) returns the registered event; processNextEvent() returns the processed event
 *    (oldest first) or null when there are no pending events.
 *  - getPendingCount() and getIndicators() (returns Indicators) are methods of EventManager.
 *  - The project's own LinkedList is used (no java.util). InvalidEventException is unchecked.
 */
class EventManagerTest {

    private EventManager manager;

    // ---------- Scenario ----------

    /** Existing elements: incident INC-1 (active, PENDING) and vehicle VEH-1 (AVAILABLE). */
    @BeforeEach
    void setUp() {
        LinkedList<Incident> incidents = new LinkedList<>();
        incidents.addLast(new Incident("INC-1", IncidentType.ROBBERY, new Position(1, 1), Severity.HIGH, "Robbery", 0, java.time.LocalDateTime.now()));

        LinkedList<Vehicle> vehicles = new LinkedList<>();
        vehicles.addLast(new Vehicle("VEH-1", VehicleType.PATROL, new Position(0, 0)));

        manager = new EventManager(incidents, vehicles);
    }

    private SimulationEvent event(EventType type, int time, String targetId) {
        return new SimulationEvent(type, time, targetId);
    }

    // ---------- registerEvent(SimulationEvent) ----------

    @Test
    void registerEvent_validEvent_remainsPending() {
        // Arrange: INCIDENT_GENERATED at second 5 for an existing incident
        SimulationEvent e = event(EventType.INCIDENT_GENERATED, 5, "INC-1");

        // Act
        SimulationEvent registered = manager.registerEvent(e);

        // Assert
        assertSame(e, registered);
        assertEquals(1, manager.getPendingCount());
    }

    @Test
    void registerEvent_nullType_isDiscarded() {
        // Arrange
        SimulationEvent e = event(null, 5, "INC-1");

        // Act + Assert
        assertThrows(InvalidEventException.class, () -> manager.registerEvent(e));
        assertEquals(0, manager.getPendingCount());
    }

    @Test
    void registerEvent_negativeTime_isDiscarded() {
        // Arrange: INCIDENT_RESOLVED at second -1
        SimulationEvent e = event(EventType.INCIDENT_RESOLVED, -1, "INC-1");

        // Act + Assert
        assertThrows(InvalidEventException.class, () -> manager.registerEvent(e));
        assertEquals(0, manager.getPendingCount());
    }

    @Test
    void registerEvent_referencesNonExistentElement_isDiscarded() {
        // Arrange: vehicle "VEH-999" does not exist
        SimulationEvent e = event(EventType.VEHICLE_STATUS_CHANGED, 5, "VEH-999");

        // Act + Assert
        assertThrows(InvalidEventException.class, () -> manager.registerEvent(e));
        assertEquals(0, manager.getPendingCount());
    }

    @Test
    void registerEvent_invalidEventDoesNotAffectTheOthers() {
        // Arrange: valid A, invalid B, valid C
        SimulationEvent a = event(EventType.INCIDENT_GENERATED, 5, "INC-1");
        SimulationEvent b = event(EventType.VEHICLE_STATUS_CHANGED, 6, "VEH-999");
        SimulationEvent c = event(EventType.VEHICLE_STATUS_CHANGED, 8, "VEH-1");

        // Act
        manager.registerEvent(a);
        assertThrows(InvalidEventException.class, () -> manager.registerEvent(b));
        manager.registerEvent(c);

        // Assert: 2 pending, processed A and then C
        assertEquals(2, manager.getPendingCount());
        assertSame(a, manager.processNextEvent());
        assertSame(c, manager.processNextEvent());
    }

    // ---------- processNextEvent() ----------

    @Test
    void processNextEvent_twoEvents_areProcessedInOrderOfOccurrence() {
        // Arrange: INCIDENT_GENERATED (second 5) and VEHICLE_STATUS_CHANGED (second 8)
        manager.registerEvent(event(EventType.INCIDENT_GENERATED, 5, "INC-1"));
        manager.registerEvent(event(EventType.VEHICLE_STATUS_CHANGED, 8, "VEH-1"));

        // Act
        SimulationEvent first = manager.processNextEvent();
        SimulationEvent second = manager.processNextEvent();

        // Assert
        assertEquals(EventType.INCIDENT_GENERATED, first.getType());
        assertEquals(EventType.VEHICLE_STATUS_CHANGED, second.getType());
        assertEquals(0, manager.getPendingCount());
    }

    @Test
    void processNextEvent_incidentGenerated_updatesIndicators() {
        // Arrange: indicators start at 0
        assertEquals(0, manager.getIndicators().getTotalIncidents());
        manager.registerEvent(event(EventType.INCIDENT_GENERATED, 5, "INC-1"));

        // Act
        manager.processNextEvent();
        Indicators indicators = manager.getIndicators();

        // Assert
        assertEquals(1, indicators.getTotalIncidents());
    }

    @Test
    void processNextEvent_noPendingEvents_returnsNullWithoutError() {
        // Act: assertDoesNotThrow-style check, the call must not raise any exception
        SimulationEvent result = null;
        try {
            result = manager.processNextEvent();
        } catch (RuntimeException ex) {
            fail("processNextEvent() must not throw when there are no pending events");
        }

        // Assert
        assertNull(result);
        assertEquals(0, manager.getPendingCount());
    }
}
