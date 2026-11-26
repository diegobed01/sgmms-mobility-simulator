package model;

import exceptions.PersistenceException;
import model.structures.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-16 - Manage the persistence of the simulation.
 * Methods under test:
 *  - PersistenceManager.saveState(SimulationState, String path)
 *  - PersistenceManager.loadState(String path)
 *
 * Each test writes into a temporary directory that JUnit creates and deletes automatically.
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new PersistenceManager(); saveState returns a confirmation String; loadState returns a SimulationState.
 *  - new SimulationState() with getters/setters: score, cycle, nextIdCounter,
 *    activeIncidents (LinkedList<Incident>) and vehicles (LinkedList<Vehicle>); and getIndicators().
 *  - SimulationState, Incident, Vehicle and Position implement java.io.Serializable.
 *  - PersistenceException is CHECKED (extends SGMMSException, see SGMMSExceptionTest), so the
 *    tests that call saveState/loadState directly declare it.
 */
class PersistenceManagerTest {

    @TempDir
    File tempDir;

    private PersistenceManager manager;
    private SimulationState state;

    // ---------- Scenario ----------

    /** Score 190, cycle 15, ID counter 7, 2 active incidents and 1 vehicle EN_ROUTE at (2,2). */
    @BeforeEach
    void setUp() {
        manager = new PersistenceManager();

        Incident robbery = new Incident("INC-1", IncidentType.ROBBERY, new Position(1, 1), Severity.HIGH, "Robbery",
                0, LocalDateTime.of(2026, 11, 21, 10, 0));
        Incident fire = new Incident("INC-2", IncidentType.FIRE, new Position(0, 2), Severity.MEDIUM, "Fire",
                5, LocalDateTime.of(2026, 11, 21, 10, 5));
        fire.setStatus(IncidentStatus.IN_PROGRESS);
        LinkedList<Incident> incidents = new LinkedList<>();
        incidents.addLast(robbery);
        incidents.addLast(fire);

        Vehicle vehicle = new Vehicle("VEH-1", VehicleType.PATROL, new Position(2, 2));
        vehicle.setStatus(VehicleStatus.EN_ROUTE);
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        vehicles.addLast(vehicle);

        state = new SimulationState();
        state.setScore(190);
        state.setCycle(15);
        state.setNextIdCounter(7);
        state.setActiveIncidents(incidents);
        state.setVehicles(vehicles);
    }

    private String pathOf(String fileName) {
        return new File(tempDir, fileName).getAbsolutePath();
    }

    private void assertStateUnchanged() {
        assertEquals(190, state.getScore());
        assertEquals(15, state.getCycle());
        assertEquals(7, state.getNextIdCounter());
        assertEquals(2, state.getActiveIncidents().size());
        assertEquals(1, state.getVehicles().size());
    }

    // ---------- saveState(SimulationState, String path) ----------

    @Test
    void saveState_validState_createsFileAndConfirms() throws PersistenceException {
        // Arrange
        String path = pathOf("state.ser");

        // Act
        String message = manager.saveState(state, path);

        // Assert
        File file = new File(path);
        assertTrue(file.exists());
        assertTrue(file.length() > 0);
        assertNotNull(message);
        assertFalse(message.trim().isEmpty());
    }

    @Test
    void saveState_nullState_throwsAndCreatesNoFile() {
        // Arrange
        String path = pathOf("state.ser");

        // Act + Assert
        assertThrows(PersistenceException.class, () -> manager.saveState(null, path));
        assertFalse(new File(path).exists());
    }

    @Test
    void saveState_nonExistentDirectory_throwsAndKeepsCurrentState() {
        // Arrange: the directory "missing_dir" does not exist
        String path = pathOf("missing_dir" + File.separator + "state.ser");

        // Act + Assert
        assertThrows(PersistenceException.class, () -> manager.saveState(state, path));
        assertStateUnchanged();
    }

    // ---------- loadState(String path) ----------

    @Test
    void loadState_afterSave_preservesWholeState() throws PersistenceException {
        // Arrange
        String path = pathOf("state.ser");
        manager.saveState(state, path);

        // Act
        SimulationState loaded = manager.loadState(path);

        // Assert
        assertEquals(190, loaded.getScore());
        assertEquals(15, loaded.getCycle());
        assertEquals(7, loaded.getNextIdCounter());
        assertEquals(2, loaded.getActiveIncidents().size());
        assertEquals("INC-1", loaded.getActiveIncidents().get(0).getId());
        assertEquals("INC-2", loaded.getActiveIncidents().get(1).getId());
        assertEquals(1, loaded.getVehicles().size());
        Vehicle vehicle = loaded.getVehicles().get(0);
        assertEquals(VehicleStatus.EN_ROUTE, vehicle.getStatus());
        assertEquals(new Position(2, 2), vehicle.getPosition());
    }

    @Test
    void loadState_restoredIndicators_areConsistent() throws PersistenceException {
        // Arrange
        String path = pathOf("state.ser");
        manager.saveState(state, path);
        SimulationState loaded = manager.loadState(path);

        // Act
        Indicators indicators = loaded.getIndicators();

        // Assert
        assertEquals(2, indicators.getTotalIncidents());
        assertEquals(indicators.getAccidents() + indicators.getRobberies() + indicators.getFires(),
                indicators.getTotalIncidents());
    }

    @Test
    void loadState_nonExistentFile_throwsAndKeepsCurrentState() {
        // Arrange
        String path = pathOf("missing.ser");

        // Act + Assert
        assertThrows(PersistenceException.class, () -> manager.loadState(path));
        assertStateUnchanged();
    }

    @Test
    void loadState_corruptFile_throwsPersistenceException() throws IOException {
        // Arrange: plain text saved with a .ser extension
        File file = new File(tempDir, "corrupt.ser");
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("contenido no serializado");
        }

        // Act + Assert
        assertThrows(PersistenceException.class, () -> manager.loadState(file.getAbsolutePath()));
    }

    @Test
    void loadState_fileWithObjectOfAnotherClass_throwsPersistenceException() throws IOException {
        // Arrange: a serialized String instead of a SimulationState
        File file = new File(tempDir, "other.ser");
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject("this is a String, not a SimulationState");
        }

        // Act + Assert
        assertThrows(PersistenceException.class, () -> manager.loadState(file.getAbsolutePath()));
    }
}
