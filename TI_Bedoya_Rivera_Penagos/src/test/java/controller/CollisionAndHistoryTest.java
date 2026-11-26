package controller;

import model.Incident;
import model.IncidentType;
import model.Position;
import model.Severity;
import model.SimulationSystem;
import model.Vehicle;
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

    /** Sends PAT-01 from (0,3) to a robbery at (4,7): on the way down it passes (4,6), where BOM-02 is parked. */
    private Vehicle sendPatrolThroughTheFireTruck() {
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(4, 7), Severity.LOW, "Robo");
        system.assign("PAT-01", robbery.getId());
        return system.getVehicleManager().findVehicleById("PAT-01");
    }

    private int activeAccidentsAt(Position cell) {
        int count = 0;
        for (Incident incident : system.getIncidentManager().getActiveIncidents()) {
            if (incident.getType() == IncidentType.ACCIDENT && incident.getLocation().equals(cell)) {
                count++;
            }
        }
        return count;
    }

    @Test
    void noCollisions_atTheStart() {
        // Act
        LinkedList<Incident> accidents = system.detectCollisions();

        // Assert: the six vehicles of vehicles.json start in different cells and zones
        assertTrue(accidents.isEmpty());
    }

    @Test
    void vehicleEnteringTheCellOfAnother_causesAHighAccidentInThatSameSecond() {
        // Arrange
        Vehicle patrol = sendPatrolThroughTheFireTruck();
        for (int s = 0; s < 6; s++) {
            system.tick(); // (1,3) .. (4,3), (4,4), (4,5): no one there
        }
        assertEquals(0, activeAccidentsAt(new Position(4, 6)));

        // Act: the seventh second the patrol enters (4,6), where BOM-02 is
        system.tick();

        // Assert: the accident already exists, before anyone asks for it
        assertEquals(new Position(4, 6), patrol.getPosition());
        assertEquals(1, activeAccidentsAt(new Position(4, 6)));
        LinkedList<Incident> accidents = system.detectCollisions();
        assertEquals(1, accidents.size());
        Incident collision = accidents.getFirst();
        assertEquals(IncidentType.ACCIDENT, collision.getType());
        assertEquals(Severity.HIGH, collision.getSeverity());
        assertTrue(collision.getDescription().startsWith("Colisión"));
        assertTrue(collision.getDescription().contains("PAT-01") && collision.getDescription().contains("BOM-02"));
    }

    @Test
    void sameCollision_isRegisteredOnlyOnce() {
        // Arrange
        sendPatrolThroughTheFireTruck();
        for (int s = 0; s < 7; s++) {
            system.tick();
        }
        system.detectCollisions();

        // Act: the next seconds the patrol leaves the cell and goes on
        system.tick();
        LinkedList<Incident> again = system.detectCollisions();

        // Assert
        assertTrue(again.isEmpty());
        assertEquals(1, activeAccidentsAt(new Position(4, 6)));
    }

    @Test
    void twoVehiclesMeetingHeadOn_causeOneAccident() {
        // Arrange: on the main road PAT-01 goes right from (0,3) and AMB-01 comes down from (5,0) and goes left
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(9, 3), Severity.LOW, "Robo");
        Incident injured = system.reportIncident(IncidentType.ACCIDENT, new Position(0, 3), Severity.LOW, "Herido");
        system.assign("PAT-01", robbery.getId());
        system.assign("AMB-01", injured.getId());

        // Act: they meet around (4,3) after four seconds
        int found = 0;
        for (int s = 0; s < 6; s++) {
            system.tick();
            for (Incident accident : system.detectCollisions()) {
                if (accident.getDescription().contains("chocaron")) {
                    found++; // the detector may also warn about the routes crossing the main road (LOW)
                }
            }
        }

        // Assert
        assertEquals(1, found);
        assertTrue(activeAccidentsAt(new Position(3, 3)) + activeAccidentsAt(new Position(4, 3)) >= 1);
    }

    @Test
    void arrivingAtItsOwnIncident_isNotACollision() {
        // Arrange: two incidents in the same cell, attended by a patrol and a fire truck
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(2, 3), Severity.LOW, "Robo");
        Incident fire = system.reportIncident(IncidentType.FIRE, new Position(2, 3), Severity.LOW, "Incendio");
        system.assign("PAT-01", robbery.getId());
        DispatchActions actions = new DispatchActions(system);
        actions.assign(actions.suggest(fire.getId()).getId(), fire.getId());

        // Act
        for (int s = 0; s < 30; s++) {
            system.tick();
        }

        // Assert: both are attending at (2,3) and no accident was created there
        assertEquals(0, activeAccidentsAt(new Position(2, 3)));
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
