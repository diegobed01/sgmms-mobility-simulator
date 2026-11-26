package controller;

import exceptions.EmptyStructureException;
import exceptions.IncompatibleVehicleTypeException;
import exceptions.InvalidIncidentException;
import exceptions.SGMMSException;
import model.CityMap;
import model.DispatchManager;
import model.Incident;
import model.IncidentManager;
import model.IncidentStatus;
import model.IncidentType;
import model.Position;
import model.ScoreResult;
import model.Severity;
import model.SimulationClock;
import model.SimulationSystem;
import model.Vehicle;
import model.VehicleManager;
import model.VehicleStatus;
import model.VehicleType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-6, RF-7, RF-8, RF-14 - Dispatch panel of the "Incidentes" screen over the shared simulation:
 * propose, assign, attend, finish (the vehicle is released and the operator gets points).
 */
class DispatchActionsTest {

    private SimulationSystem system;
    private DispatchActions actions;

    @BeforeEach
    void setUp() {
        AppContext.set(null);
        system = AppContext.load();
        actions = new DispatchActions(system);
    }

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    private Incident robbery() {
        return system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.HIGH, "Robo en la vía");
    }

    @Test
    void suggest_robbery_proposesAnAvailablePatrol() {
        // Arrange
        Incident incident = robbery();

        // Act
        Vehicle candidate = actions.suggest(incident.getId());

        // Assert
        assertEquals(VehicleType.PATROL, candidate.getType());
        assertEquals(VehicleStatus.AVAILABLE, candidate.getStatus());
    }

    @Test
    void assign_suggestedVehicle_goesEnRouteWithAPlannedRoute() {
        // Arrange
        Incident incident = robbery();
        Vehicle candidate = actions.suggest(incident.getId());

        // Act
        actions.assign(candidate.getId(), incident.getId());

        // Assert
        assertEquals(VehicleStatus.EN_ROUTE, candidate.getStatus());
        assertNotNull(candidate.getPlannedRoute());
        assertEquals(candidate.getId(), incident.getAssignedVehicleId());
    }

    @Test
    void fullAttention_releasesTheVehicleAndAddsPoints() {
        // Arrange
        Incident incident = robbery();
        Vehicle candidate = actions.suggest(incident.getId());
        actions.assign(candidate.getId(), incident.getId());
        for (int second = 0; second < 60 && incident.getStatus() == IncidentStatus.PENDING; second++) {
            system.tick(); // the vehicle advances along its route until it arrives
        }

        // Act
        ScoreResult score = actions.resolve(incident.getId());

        // Assert
        assertEquals(IncidentStatus.RESOLVED, incident.getStatus());
        assertEquals(VehicleStatus.AVAILABLE, candidate.getStatus());
        assertTrue(score.getPoints() > 0);
        assertEquals(score.getUpdatedScore(), actions.getScore());
    }

    @Test
    void startAttention_byHand_putsTheIncidentInProgress() {
        // Arrange
        Incident incident = robbery();
        actions.assign(actions.suggest(incident.getId()).getId(), incident.getId());

        // Act
        actions.startAttention(incident.getId());

        // Assert
        assertEquals(IncidentStatus.IN_PROGRESS, incident.getStatus());
    }

    @Test
    void assign_ambulanceToRobbery_isRejectedAndNothingChanges() {
        // Arrange
        Incident incident = robbery();

        // Act + Assert
        assertThrows(IncompatibleVehicleTypeException.class, () -> actions.assign("AMB-01", incident.getId()));
        assertNull(incident.getAssignedVehicleId());
        assertEquals(VehicleStatus.AVAILABLE, system.getVehicleManager().findVehicleById("AMB-01").getStatus());
    }

    @Test
    void assign_withoutVehicleId_asksForIt() {
        // Arrange
        Incident incident = robbery();

        // Act
        Exception e = assertThrows(InvalidIncidentException.class, () -> actions.assign("  ", incident.getId()));

        // Assert
        assertTrue(e.getMessage().contains("vehículo"));
    }

    @Test
    void resolve_pendingIncident_isRejectedWithASGMMSException() {
        // Arrange
        Incident incident = robbery();

        // Act + Assert: the screen catches every error of the system with one catch (SGMMSException)
        assertThrows(SGMMSException.class, () -> actions.resolve(incident.getId()));
    }

    @Test
    void attendNext_withoutIncidents_throwsEmptyStructure() {
        // Act + Assert
        assertThrows(EmptyStructureException.class, () -> actions.attendNext());
    }

    @Test
    void attendNext_assignsTheMostUrgentIncident() {
        // Arrange
        system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.LOW, "Robo leve");
        Incident urgent = robbery();

        // Act
        Incident attended = actions.attendNext();

        // Assert
        assertSame(urgent, attended);
        assertNotNull(attended.getAssignedVehicleId());
    }

    @Test
    void withoutSharedSimulation_worksOverItsOwnManagersWithoutScore() {
        // Arrange
        CityMap map = system.getMap();
        VehicleManager vehicles = new VehicleManager(map);
        vehicles.registerVehicle("PAT-09", VehicleType.PATROL, new Position(0, 3));
        IncidentManager incidents = new IncidentManager(map, new SimulationClock(), vehicles);
        DispatchActions own = new DispatchActions(new DispatchManager(incidents, vehicles));
        Incident incident = incidents.registerIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.LOW, "x");
        own.assign("PAT-09", incident.getId());
        own.startAttention(incident.getId());

        // Act
        ScoreResult score = own.resolve(incident.getId());

        // Assert
        assertNull(score);
        assertEquals(0, own.getScore());
        assertFalse(own.isShared());
        assertEquals(VehicleStatus.AVAILABLE, vehicles.findVehicleById("PAT-09").getStatus());
    }
}
