package controller;

import model.Incident;
import model.IncidentType;
import model.Position;
import model.Severity;
import model.SimulationSystem;
import model.Vehicle;
import model.VehicleStatus;
import model.structures.LinkedList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-4 - Collisions between vehicles generate accidents; RF-17 - the history keeps the movements and
 * actions of the operator and the last one can be consulted.
 */
class CollisionAndHistoryTest {

    private SimulationSystem system;

    @BeforeEach
    void setUp() {
        AppContext.set(null);
        system = AppContext.load();
    }

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    /** Sends a vehicle to an incident and advances until it is attending there. */
    private Vehicle sendTo(Incident incident) {
        DispatchActions actions = new DispatchActions(system);
        Vehicle vehicle = actions.suggest(incident.getId());
        actions.assign(vehicle.getId(), incident.getId());
        for (int s = 0; s < 60 && vehicle.getStatus() == VehicleStatus.EN_ROUTE; s++) {
            system.tick();
        }
        return vehicle;
    }

    @Test
    void noCollisions_atTheStart() {
        // Act
        LinkedList<Incident> accidents = system.detectCollisions();

        // Assert: the six vehicles of vehicles.json start in different cells and zones
        assertTrue(accidents.isEmpty());
    }

    @Test
    void twoVehiclesInTheSameCell_generateAHighAccident() {
        // Arrange: a patrol and a fire truck attend two incidents in the same cell
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(2, 3), Severity.LOW, "Robo");
        Incident fire = system.reportIncident(IncidentType.FIRE, new Position(2, 3), Severity.LOW, "Incendio");
        sendTo(robbery);
        sendTo(fire);

        // Act
        LinkedList<Incident> accidents = system.detectCollisions();

        // Assert
        assertEquals(1, accidents.size());
        Incident collision = accidents.getFirst();
        assertEquals(IncidentType.ACCIDENT, collision.getType());
        assertEquals(new Position(2, 3), collision.getLocation());
        assertEquals(Severity.HIGH, collision.getSeverity());
        assertTrue(collision.getDescription().startsWith("Colisión"));
    }

    @Test
    void sameCollision_isRegisteredOnlyOnce() {
        // Arrange
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(2, 3), Severity.LOW, "Robo");
        Incident fire = system.reportIncident(IncidentType.FIRE, new Position(2, 3), Severity.LOW, "Incendio");
        sendTo(robbery);
        sendTo(fire);
        int before = system.getIncidentManager().getActiveIncidentCount();
        system.detectCollisions();

        // Act: next second, the vehicles are still in the same cell
        LinkedList<Incident> again = system.detectCollisions();

        // Assert
        assertTrue(again.isEmpty());
        assertEquals(before + 1, system.getIncidentManager().getActiveIncidentCount());
    }

    @Test
    void history_withoutActions_saysSo() {
        // Assert
        assertEquals(0, system.getHistory().getSize());
        assertTrue(system.getLastActionText().contains("no hay acciones"));
    }

    @Test
    void history_keepsAssignAndResolveAsLastAction() {
        // Arrange
        DispatchActions actions = new DispatchActions(system);
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.HIGH, "Robo");
        Vehicle patrol = actions.suggest(robbery.getId());

        // Act
        actions.assign(patrol.getId(), robbery.getId());
        String afterAssign = system.getLastActionText();
        actions.startAttention(robbery.getId());
        actions.resolve(robbery.getId());

        // Assert
        assertTrue(afterAssign.contains(patrol.getId()) && afterAssign.contains(robbery.getId()));
        assertEquals(3, system.getHistory().getSize());
        assertTrue(system.getLastActionText().contains(robbery.getId()));
    }

    @Test
    void operatorMovement_withTheKeys_isRecordedInTheHistory() {
        // Arrange
        OperatorKeyHandler keys = new OperatorKeyHandler(system.getOperator());

        // Act
        OperatorKeyHandler.Outcome outcome = keys.handle("D");

        // Assert
        assertEquals(OperatorKeyHandler.Outcome.MOVED, outcome);
        assertEquals(1, system.getHistory().getSize());
        assertTrue(system.getLastActionText().startsWith("Movimiento"));
    }
}
