package model;

import exceptions.InvalidIndicatorDataException;
import model.structures.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-13 - Update indicators in real time.
 * Methods under test:
 *  - IndicatorService.getIndicators()
 *  - IndicatorService.refresh(LinkedList<Incident>, LinkedList<Vehicle>, int score)
 *
 * Convention: Position(x, y) where x = column and y = row.
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new IndicatorService()  : starts with every indicator at 0.
 *  - getIndicators() returns an Indicators object with: getTotalIncidents(), getAccidents(),
 *    getRobberies(), getFires(), getAvailableVehicles(), getScore().
 *  - refresh(...) receives the project's own LinkedList (no java.util), as the course forbids java.util collections.
 *  - Incident(String id, IncidentType type, Position position, Severity severity, String description)
 *    with setStatus(IncidentStatus) and setAssignedVehicleId(String).
 *  - Vehicle(String id, VehicleType type, Position position)
 *    with setStatus(VehicleStatus) and setAssignedIncidentId(String).
 *  - InvalidIndicatorDataException is unchecked (extends RuntimeException).
 */
class IndicatorServiceTest {

    private IndicatorService service;

    @BeforeEach
    void setUp() {
        service = new IndicatorService();
    }

    // ---------- Helpers ----------

    private Incident newIncident(String id, IncidentType type, IncidentStatus status) {
        Incident incident = new Incident(id, type, new Position(1, 1), Severity.HIGH, "Test incident " + id, 0, java.time.LocalDateTime.now());
        incident.setStatus(status);
        return incident;
    }

    private Vehicle newVehicle(String id, VehicleType type) {
        return new Vehicle(id, type, new Position(0, 0)); // AVAILABLE by default
    }

    private void assertIndicators(int total, int accidents, int robberies, int fires, int available, int score) {
        Indicators i = service.getIndicators();
        assertEquals(total, i.getTotalIncidents());
        assertEquals(accidents, i.getAccidents());
        assertEquals(robberies, i.getRobberies());
        assertEquals(fires, i.getFires());
        assertEquals(available, i.getAvailableVehicles());
        assertEquals(score, i.getScore());
    }

    // ---------- getIndicators() ----------

    @Test
    void getIndicators_activeIncidentsByType_reflectsEachTypeAndConsistentTotal() {
        // Arrange: 2 ROBBERY, 1 FIRE and 1 ACCIDENT active
        LinkedList<Incident> incidents = new LinkedList<>();
        incidents.addLast(newIncident("INC-1", IncidentType.ROBBERY, IncidentStatus.PENDING));
        incidents.addLast(newIncident("INC-2", IncidentType.ROBBERY, IncidentStatus.PENDING));
        incidents.addLast(newIncident("INC-3", IncidentType.FIRE, IncidentStatus.PENDING));
        incidents.addLast(newIncident("INC-4", IncidentType.ACCIDENT, IncidentStatus.PENDING));
        service.refresh(incidents, new LinkedList<Vehicle>(), 0);

        // Act
        Indicators i = service.getIndicators();

        // Assert
        assertEquals(4, i.getTotalIncidents());
        assertEquals(2, i.getRobberies());
        assertEquals(1, i.getFires());
        assertEquals(1, i.getAccidents());
        assertEquals(i.getAccidents() + i.getRobberies() + i.getFires(), i.getTotalIncidents());
    }

    @Test
    void getIndicators_pendingAndInProgressAreActiveResolvedIsNot() {
        // Arrange: only the active ones (PENDING and IN_PROGRESS) are passed; RESOLVED is excluded by the caller
        LinkedList<Incident> active = new LinkedList<>();
        active.addLast(newIncident("INC-1", IncidentType.ROBBERY, IncidentStatus.PENDING));
        active.addLast(newIncident("INC-2", IncidentType.FIRE, IncidentStatus.IN_PROGRESS));
        service.refresh(active, new LinkedList<Vehicle>(), 0);

        // Act
        Indicators i = service.getIndicators();

        // Assert
        assertEquals(2, i.getTotalIncidents());
    }

    @Test
    void getIndicators_assignedVehicle_isNotCountedAsAvailable() {
        // Arrange: 3 AVAILABLE vehicles, one assigned to a compatible incident
        Incident accident = newIncident("INC-1", IncidentType.ACCIDENT, IncidentStatus.PENDING);
        Vehicle ambulance = newVehicle("VEH-1", VehicleType.AMBULANCE);
        Vehicle patrol = newVehicle("VEH-2", VehicleType.PATROL);
        Vehicle fireTruck = newVehicle("VEH-3", VehicleType.FIRE_TRUCK);
        ambulance.setStatus(VehicleStatus.EN_ROUTE);
        ambulance.setAssignedIncidentId(accident.getId());
        accident.setAssignedVehicleId(ambulance.getId());

        LinkedList<Incident> incidents = new LinkedList<>();
        incidents.addLast(accident);
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        vehicles.addLast(ambulance);
        vehicles.addLast(patrol);
        vehicles.addLast(fireTruck);
        service.refresh(incidents, vehicles, 0);

        // Act
        Indicators i = service.getIndicators();

        // Assert
        assertEquals(2, i.getAvailableVehicles());
        assertTrue(i.getAvailableVehicles() <= vehicles.size());
    }

    @Test
    void getIndicators_operatorScore_isReflected() {
        // Arrange: operator with score 120
        service.refresh(new LinkedList<Incident>(), new LinkedList<Vehicle>(), 120);

        // Act + Assert
        assertEquals(120, service.getIndicators().getScore());
    }

    @Test
    void getIndicators_noData_allIndicatorsAreZero() {
        // Arrange: service without incidents, vehicles or score (created in setUp)

        // Act + Assert
        assertIndicators(0, 0, 0, 0, 0, 0);
    }

    // ---------- refresh(LinkedList<Incident>, LinkedList<Vehicle>, int) ----------

    @Test
    void refresh_nullIncidents_throwsAndKeepsPreviousValues() {
        // Arrange: valid state with 2 active incidents and score 50
        LinkedList<Incident> incidents = new LinkedList<>();
        incidents.addLast(newIncident("INC-1", IncidentType.ROBBERY, IncidentStatus.PENDING));
        incidents.addLast(newIncident("INC-2", IncidentType.FIRE, IncidentStatus.IN_PROGRESS));
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        service.refresh(incidents, vehicles, 50);

        // Act + Assert
        assertThrows(InvalidIndicatorDataException.class, () -> service.refresh(null, vehicles, 50));
        assertEquals(2, service.getIndicators().getTotalIncidents());
        assertEquals(50, service.getIndicators().getScore());
    }

    @Test
    void refresh_negativeScore_throwsAndKeepsPreviousValues() {
        // Arrange: valid state
        LinkedList<Incident> incidents = new LinkedList<>();
        incidents.addLast(newIncident("INC-1", IncidentType.ACCIDENT, IncidentStatus.PENDING));
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        vehicles.addLast(newVehicle("VEH-1", VehicleType.PATROL));
        service.refresh(incidents, vehicles, 80);

        // Act + Assert
        assertThrows(InvalidIndicatorDataException.class, () -> service.refresh(incidents, vehicles, -10));
        assertIndicators(1, 1, 0, 0, 1, 80);
    }

    @Test
    void refresh_listWithResolvedIncident_throwsInvalidIndicatorDataException() {
        // Arrange: list of "active" incidents that includes a RESOLVED one
        LinkedList<Incident> incidents = new LinkedList<>();
        incidents.addLast(newIncident("INC-1", IncidentType.ROBBERY, IncidentStatus.PENDING));
        incidents.addLast(newIncident("INC-2", IncidentType.FIRE, IncidentStatus.RESOLVED));
        LinkedList<Vehicle> vehicles = new LinkedList<>();

        // Act + Assert
        assertThrows(InvalidIndicatorDataException.class, () -> service.refresh(incidents, vehicles, 0));
    }
}
