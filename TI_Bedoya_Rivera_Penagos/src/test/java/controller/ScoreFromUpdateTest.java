package controller;

import exceptions.SGMMSException;
import model.Incident;
import model.IncidentStatus;
import model.IncidentType;
import model.Position;
import model.ScoreResult;
import model.Severity;
import model.SimulationSystem;
import model.Vehicle;
import model.VehicleStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-14 - Resolving an incident from the "Actualizar" form of the incident screen also adds the points
 * to the operator, the same as the "Finalizar" button.
 */
class ScoreFromUpdateTest {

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

    @Test
    void updateToInProgress_andThenResolved_addsThePoints() {
        // Arrange
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.HIGH, "Robo");
        Vehicle patrol = actions.suggest(robbery.getId());

        // Act
        actions.changeStatus(robbery, IncidentStatus.IN_PROGRESS, patrol.getId());
        ScoreResult score = actions.changeStatus(robbery, IncidentStatus.RESOLVED, null);

        // Assert
        assertNotNull(score);
        assertTrue(score.getPoints() > 0);
        assertEquals(score.getPoints(), system.getOperator().getScore());
        assertEquals(IncidentStatus.RESOLVED, robbery.getStatus());
        assertEquals(VehicleStatus.AVAILABLE, patrol.getStatus());
    }

    @Test
    void updateToInProgress_withAnAssignedVehicle_onlyStartsTheAttention() {
        // Arrange
        Incident fire = system.reportIncident(IncidentType.FIRE, new Position(3, 0), Severity.MEDIUM, "Incendio");
        Vehicle truck = actions.suggest(fire.getId());
        actions.assign(truck.getId(), fire.getId());

        // Act
        ScoreResult score = actions.changeStatus(fire, IncidentStatus.IN_PROGRESS, "");

        // Assert
        assertNull(score);
        assertEquals(IncidentStatus.IN_PROGRESS, fire.getStatus());
        assertEquals(truck.getId(), fire.getAssignedVehicleId());
    }

    @Test
    void updateToInProgress_withoutVehicle_isRejected() {
        // Arrange
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.LOW, "Robo");

        // Act + Assert
        SGMMSException error = assertThrows(SGMMSException.class,
                () -> actions.changeStatus(robbery, IncidentStatus.IN_PROGRESS, " "));
        assertTrue(error.getMessage().contains("vehículo"));
        assertEquals(IncidentStatus.PENDING, robbery.getStatus());
    }

    @Test
    void updateToResolved_whilePending_isRejectedWithoutPoints() {
        // Arrange
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.LOW, "Robo");

        // Act + Assert
        assertThrows(SGMMSException.class, () -> actions.changeStatus(robbery, IncidentStatus.RESOLVED, null));
        assertEquals(0, system.getOperator().getScore());
    }

    @Test
    void onlyInProgressAndResolved_goThroughTheDispatch() {
        // Assert
        assertTrue(DispatchActions.goesThroughDispatch(IncidentStatus.IN_PROGRESS));
        assertTrue(DispatchActions.goesThroughDispatch(IncidentStatus.RESOLVED));
        assertFalse(DispatchActions.goesThroughDispatch(IncidentStatus.PENDING));
        assertFalse(DispatchActions.goesThroughDispatch(null));
    }
}
