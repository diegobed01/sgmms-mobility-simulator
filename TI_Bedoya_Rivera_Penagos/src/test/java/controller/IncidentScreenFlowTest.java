package controller;

import exceptions.InvalidIncidentException;
import exceptions.InvalidStatusTransitionException;
import exceptions.VehicleNotFoundException;
import model.CityMap;
import model.Incident;
import model.IncidentManager;
import model.IncidentStatus;
import model.IncidentType;
import model.Position;
import model.Severity;
import model.SimulationClock;
import model.VehicleManager;
import model.VehicleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * "Incidentes" screen - the same steps the buttons do, without the window:
 * read the fields with IncidentForm and call IncidentManager.
 */
class IncidentScreenFlowTest {

    private IncidentManager incidents;

    /** 2 x 3 map with an obstacle at (1,1) and one patrol registered. */
    private void setupStage() {
        CityMap map = new CityMap(new int[][]{
                {0, 0, 0},
                {0, 1, 0}
        });
        VehicleManager vehicles = new VehicleManager(map);
        vehicles.registerVehicle("PAT-01", VehicleType.PATROL, new Position(0, 0));
        incidents = new IncidentManager(map, new SimulationClock(), vehicles);
    }

    private Incident register(String x, String y) {
        Position location = new Position(IncidentForm.coordinate(x, "x"), IncidentForm.coordinate(y, "y"));
        return incidents.registerIncident(IncidentType.ACCIDENT, location, Severity.HIGH, "Choque");
    }

    @Test
    void registerAssignAndResolve_validFields_incidentEndsResolved() {
        // Arrange
        setupStage();
        Incident created = register("2", "0");

        // Act: "Actualizar" twice, as the operator would do
        incidents.updateIncident(created.getId(), IncidentStatus.IN_PROGRESS,
                IncidentForm.optionalId("pat-01"), IncidentForm.resolutionTime(""));
        Incident resolved = incidents.updateIncident(created.getId(), IncidentStatus.RESOLVED,
                IncidentForm.optionalId(""), IncidentForm.resolutionTime("30"));

        // Assert
        assertEquals(IncidentStatus.RESOLVED, resolved.getStatus());
        assertEquals("PAT-01", resolved.getAssignedVehicleId());
        assertEquals(30, resolved.getResolutionTime());
        assertEquals(0, incidents.getActiveIncidents().size());
        assertSame(resolved, incidents.findIncidentById(IncidentForm.requiredId("inc-1", "incidente")));
    }

    @Test
    void register_onObstacle_isRejectedAndNothingIsAdded() {
        // Arrange
        setupStage();

        // Act + Assert
        assertThrows(InvalidIncidentException.class, () -> register("1", "1"));
        assertEquals(0, incidents.getActiveIncidents().size());
    }

    @Test
    void update_forbiddenStepsOrUnknownVehicle_leaveIncidentPending() {
        // Arrange
        setupStage();
        Incident created = register("0", "1");

        // Act + Assert
        assertThrows(InvalidStatusTransitionException.class,
                () -> incidents.updateIncident(created.getId(), IncidentStatus.IN_PROGRESS, null, null));
        assertThrows(VehicleNotFoundException.class,
                () -> incidents.updateIncident(created.getId(), null, IncidentForm.optionalId("amb-99"), null));
        assertEquals(IncidentStatus.PENDING, created.getStatus());
        assertNull(created.getAssignedVehicleId());
    }
}
