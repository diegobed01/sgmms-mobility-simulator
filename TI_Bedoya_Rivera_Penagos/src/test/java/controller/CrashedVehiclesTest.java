package controller;

import exceptions.InvalidAssignmentException;
import model.Incident;
import model.IncidentStatus;
import model.IncidentType;
import model.Position;
import model.Severity;
import model.SimulationSystem;
import model.Vehicle;
import model.VehicleStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-4 - The two vehicles of a collision stay where they crashed until the accident is resolved; then they
 * are moved to the closest free road cells next to it. No vehicle ever disappears.
 */
class CrashedVehiclesTest {

    private static final Position CRASH = new Position(4, 6);

    private SimulationSystem system;
    private DispatchActions actions;
    private Vehicle patrol;
    private Vehicle fireTruck;
    private Incident robbery;

    @BeforeEach
    void setUp() {
        AppContext.set(null);
        system = AppContext.load();
        actions = new DispatchActions(system);
        patrol = system.getVehicleManager().findVehicleById("PAT-01");
        fireTruck = system.getVehicleManager().findVehicleById("BOM-02");
    }

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    /** PAT-01 goes from (0,3) to a robbery at (4,7) and, on the seventh second, hits BOM-02 parked at (4,6). */
    private Incident crash() {
        robbery = system.reportIncident(IncidentType.ROBBERY, new Position(4, 7), Severity.LOW, "Robo");
        system.assign("PAT-01", robbery.getId());
        for (int s = 0; s < 7; s++) {
            system.tick();
        }
        return system.detectCollisions().getFirst();
    }

    /** Sends the suggested ambulance to the accident and waits until it is being attended. */
    private void attend(Incident accident) {
        actions.assign(actions.suggest(accident.getId()).getId(), accident.getId());
        for (int s = 0; s < 40 && accident.getStatus() == IncidentStatus.PENDING; s++) {
            system.tick();
        }
        assertEquals(IncidentStatus.IN_PROGRESS, accident.getStatus());
    }

    private static int distance(Position a, Position b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
    }

    @Test
    void crashedVehicles_stayInTheCellWhileTheAccidentIsNotResolved() {
        // Arrange
        Incident accident = crash();

        // Act
        for (int s = 0; s < 15; s++) {
            system.tick();
        }

        // Assert: the patrol does not go on to its robbery and nobody leaves (4,6)
        assertEquals(CRASH, patrol.getPosition());
        assertEquals(CRASH, fireTruck.getPosition());
        assertEquals(VehicleStatus.EN_ROUTE, patrol.getStatus());
        assertEquals(accident.getId(), system.getBlockingAccident("PAT-01"));
        assertEquals(accident.getId(), system.getBlockingAccident("BOM-02"));
    }

    @Test
    void crashedVehicle_isNotSuggestedAndCannotBeAssigned() {
        // Arrange
        crash();
        Incident fire = system.reportIncident(IncidentType.FIRE, new Position(4, 4), Severity.HIGH, "Incendio");

        // Act
        Vehicle suggested = actions.suggest(fire.getId());
        InvalidAssignmentException error = assertThrows(InvalidAssignmentException.class,
                () -> system.assign("BOM-02", fire.getId()));

        // Assert: BOM-02 is the closest fire truck, but it crashed, so BOM-01 is proposed
        assertEquals("BOM-01", suggested.getId());
        assertTrue(error.getMessage().contains("chocó"));
        assertEquals(VehicleStatus.AVAILABLE, fireTruck.getStatus());
    }

    @Test
    void resolvingTheAccident_movesTheThreeVehiclesNextToIt_andFreesThem() {
        // Arrange
        Incident accident = crash();
        attend(accident);
        Vehicle ambulance = system.getVehicleManager().findVehicleById(accident.getAssignedVehicleId());

        // Act
        system.resolve(accident.getId());

        // Assert: the two crashed vehicles and the ambulance are on road cells right next to the accident,
        // each one in its own cell, and the accident cell is free
        Vehicle[] three = {patrol, fireTruck, ambulance};
        for (int i = 0; i < three.length; i++) {
            assertEquals(1, distance(CRASH, three[i].getPosition()), three[i].getId());
            assertTrue(system.getNetwork().isDrivable(three[i].getPosition()), three[i].getId());
            for (int j = i + 1; j < three.length; j++) {
                assertNotEquals(three[i].getPosition(), three[j].getPosition());
            }
        }
        assertNotEquals(robbery.getLocation(), patrol.getPosition()); // the cell of the robbery is not "free"
        assertNull(system.getBlockingAccident("PAT-01"));
        assertNull(system.getBlockingAccident("BOM-02"));
    }

    @Test
    void afterTheAccident_thePatrolGoesOnToItsRobbery() {
        // Arrange
        Incident accident = crash();
        attend(accident);
        system.resolve(accident.getId());

        // Act
        for (int s = 0; s < 10 && robbery.getStatus() == IncidentStatus.PENDING; s++) {
            system.tick();
        }

        // Assert
        assertEquals(IncidentStatus.IN_PROGRESS, robbery.getStatus());
        assertEquals(robbery.getLocation(), patrol.getPosition());
    }

    @Test
    void noVehicleDisappears_duringTheWholeCrash() {
        // Arrange
        int fleet = system.getVehicleManager().getAllVehicles().size();
        Incident accident = crash();

        // Act
        attend(accident);
        system.resolve(accident.getId());
        for (int s = 0; s < 10; s++) {
            system.tick();
        }

        // Assert: the same vehicles, all of them inside the map
        assertEquals(fleet, system.getVehicleManager().getAllVehicles().size());
        for (Vehicle vehicle : system.getVehicleManager().getAllVehicles()) {
            assertTrue(system.getMap().isInside(vehicle.getPosition()), vehicle.getId());
        }
    }

    @Test
    void thirdVehicleHittingTheCrash_alsoWaitsForTheSameAccident() {
        // Arrange: PAT-02 is sent from (9,7) to a robbery at (0,6); its route passes along row 6
        Incident accident = crash();
        Incident other = system.reportIncident(IncidentType.ROBBERY, new Position(2, 6), Severity.LOW, "Robo");
        system.assign("PAT-02", other.getId());
        Vehicle second = system.getVehicleManager().findVehicleById("PAT-02");

        // Act
        for (int s = 0; s < 20 && !CRASH.equals(second.getPosition()); s++) {
            system.tick();
        }

        // Assert: it crashed into them too, and no second accident was created there
        assertEquals(CRASH, second.getPosition());
        assertEquals(accident.getId(), system.getBlockingAccident("PAT-02"));
        int accidents = 0;
        for (Incident incident : system.getIncidentManager().getActiveIncidents()) {
            if (incident.getType() == IncidentType.ACCIDENT && incident.getLocation().equals(CRASH)) {
                accidents++;
            }
        }
        assertEquals(1, accidents);
    }

    /** PAT-01 goes down column 0 to a robbery at (1,7) and hits AMB-02 parked at (0,7). */
    private Incident crashIntoAmbulance() {
        Incident other = system.reportIncident(IncidentType.ROBBERY, new Position(1, 7), Severity.LOW, "Robo");
        system.assign("PAT-01", other.getId());
        for (int s = 0; s < 4; s++) {
            system.tick();
        }
        for (Incident accident : system.detectCollisions()) {
            if (accident.getDescription().contains("chocaron")) {
                return accident;
            }
        }
        return fail("PAT-01 no chocó con AMB-02");
    }

    @Test
    void crashedAmbulance_doesNotAttendItsOwnAccident_theOtherOneComes() {
        // Arrange
        Incident accident = crashIntoAmbulance();
        assertEquals(new Position(0, 7), accident.getLocation());

        // Act
        Vehicle suggested = actions.suggest(accident.getId());

        // Assert
        assertEquals("AMB-01", suggested.getId());
        assertThrows(InvalidAssignmentException.class, () -> system.assign("AMB-02", accident.getId()));
    }

    @Test
    void crashedAmbulance_waitsForTheOtherOne_evenIfItIsBusy() {
        // Arrange: AMB-01 is already going to another accident
        Incident first = system.reportIncident(IncidentType.ACCIDENT, new Position(9, 3), Severity.LOW, "Herido");
        system.assign("AMB-01", first.getId());
        Incident accident = crashIntoAmbulance();

        // Act
        Vehicle suggested = system.getDispatchManager().suggestVehicle(accident.getId());

        // Assert: nobody is proposed now; AMB-01 will be proposed when it finishes
        assertNull(suggested);
    }

    @Test
    void twoAmbulancesCrashing_oneAttendsWhereItIs_andTheTripGoesOnWithoutCrashingAgain() {
        // Arrange: PAT-01 leaves first; AMB-02 goes from (0,7) to a shop at (6,0) and hits AMB-01 at (5,0)
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(9, 3), Severity.LOW, "Robo");
        system.assign("PAT-01", robbery.getId());
        Incident injured = system.reportIncident(IncidentType.ACCIDENT, new Position(6, 0), Severity.LOW, "Herido");
        system.assign("AMB-02", injured.getId());
        Vehicle first = system.getVehicleManager().findVehicleById("AMB-01");
        Vehicle second = system.getVehicleManager().findVehicleById("AMB-02");
        for (int s = 0; s < 20 && system.getBlockingAccident("AMB-01") == null; s++) {
            system.tick();
        }
        Incident crash = system.getIncidentManager().findIncidentById(system.getBlockingAccident("AMB-01"));
        assertEquals(new Position(5, 0), crash.getLocation());

        // Act: there is no other ambulance, so one of the crashed ones attends it without moving
        Vehicle suggested = actions.suggest(crash.getId());
        Position from = suggested.getPosition();
        attend(crash);
        system.resolve(crash.getId());
        for (int s = 0; s < 10 && injured.getStatus() == IncidentStatus.PENDING; s++) {
            system.tick();
        }

        // Assert
        assertEquals(new Position(5, 0), from);
        assertNotEquals(crash.getLocation(), first.getPosition());
        assertNotEquals(first.getPosition(), second.getPosition());
        assertEquals(IncidentStatus.IN_PROGRESS, injured.getStatus());
        assertNull(system.getBlockingAccident("AMB-01"));
        assertNull(system.getBlockingAccident("AMB-02"));
    }

    @TempDir
    File folder;

    @Test
    void savedGame_keepsTheCrashedVehiclesStopped() {
        // Arrange
        Incident accident = crash();
        String file = new File(folder, "choque.ser").getAbsolutePath();

        // Act
        AppContext.save(file);
        SimulationSystem recovered = AppContext.loadSaved(file);
        for (int s = 0; s < 5; s++) {
            recovered.tick();
        }

        // Assert
        assertEquals(accident.getId(), recovered.getBlockingAccident("PAT-01"));
        assertEquals(accident.getId(), recovered.getBlockingAccident("BOM-02"));
        assertEquals(CRASH, recovered.getVehicleManager().findVehicleById("PAT-01").getPosition());
    }
}
