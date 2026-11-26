package model;

import exceptions.PersistenceException;
import model.structures.LinkedList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.net.URISyntaxException;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-15 / RF-16 - Los archivos JSON que trae la aplicación (src/main/resources/json) son válidos, y un
 * estado armado con ellos se puede guardar y volver a cargar con serialización.
 */
class DefaultDataTest {

    @TempDir
    File tempDir;

    private static String resource(String name) throws URISyntaxException {
        URL url = DefaultDataTest.class.getResource("/json/" + name);
        assertNotNull(url, "falta el recurso /json/" + name);
        return new File(url.toURI()).getAbsolutePath();
    }

    private static SimulationConfig loadDefaults() throws URISyntaxException {
        return new ConfigLoader().loadAll(resource("map.json"), resource("routes.json"), resource("vehicles.json"));
    }

    @Test
    void defaultFiles_loadWithoutErrors() throws URISyntaxException {
        // Act
        SimulationConfig config = loadDefaults();

        // Assert
        assertEquals(10, config.getMap().getWidth());
        assertEquals(8, config.getMap().getHeight());
        assertEquals(9, config.getRoutes().size()); // the bottom road is split around the houses (3,7) and (4,7)
        assertEquals(6, config.getVehicles().size());
    }

    @Test
    void defaultVehicles_includeEveryTypeAndStartAvailable() throws URISyntaxException {
        // Arrange
        LinkedList<Vehicle> vehicles = loadDefaults().getVehicles();
        boolean[] seen = new boolean[VehicleType.values().length];

        // Act
        for (Vehicle vehicle : vehicles) {
            seen[vehicle.getType().ordinal()] = true;
            assertEquals(VehicleStatus.AVAILABLE, vehicle.getStatus());
        }

        // Assert
        for (VehicleType type : VehicleType.values()) {
            assertTrue(seen[type.ordinal()], "falta un vehículo de tipo " + type);
        }
    }

    @Test
    void stateBuiltFromDefaults_survivesSaveAndLoad() throws URISyntaxException, PersistenceException {
        // Arrange
        SimulationConfig config = loadDefaults();
        IncidentManager incidents = new IncidentManager(config.getMap());
        incidents.registerIncident(IncidentType.FIRE, new Position(6, 0), Severity.HIGH, "Incendio en local");
        incidents.registerIncident(IncidentType.ACCIDENT, new Position(2, 3), Severity.MEDIUM, "Choque");
        SimulationState state = new SimulationState();
        state.setScore(40);
        state.setCycle(3);
        state.setNextIdCounter(3);
        state.setActiveIncidents(incidents.getActiveIncidents());
        state.setVehicles(config.getVehicles());
        PersistenceManager persistence = new PersistenceManager();
        String path = new File(tempDir, "partida.ser").getAbsolutePath();

        // Act
        persistence.saveState(state, path);
        SimulationState loaded = persistence.loadState(path);

        // Assert
        Indicators indicators = loaded.getIndicators();
        assertEquals(2, indicators.getTotalIncidents());
        assertEquals(1, indicators.getFires());
        assertEquals(1, indicators.getAccidents());
        assertEquals(6, indicators.getAvailableVehicles());
        assertEquals(40, indicators.getScore());
    }

    @Test
    void saveState_replacingAnExistingSave_leavesNoTemporaryFile() throws PersistenceException {
        // Arrange
        PersistenceManager persistence = new PersistenceManager();
        String path = new File(tempDir, "partida.ser").getAbsolutePath();
        SimulationState first = new SimulationState();
        first.setCycle(1);
        SimulationState second = new SimulationState();
        second.setCycle(2);

        // Act
        persistence.saveState(first, path);
        persistence.saveState(second, path);

        // Assert
        assertEquals(2, persistence.loadState(path).getCycle());
        assertFalse(new File(path + ".tmp").exists());
    }
}
