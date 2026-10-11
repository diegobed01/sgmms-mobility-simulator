package model;

import exceptions.InvalidConfigurationException;
import model.structures.LinkedList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-15 - Manage the initial configuration through JSON.
 * Methods under test:
 *  - ConfigLoader.loadMap(String path)
 *  - ConfigLoader.loadRoutes(String path, CityMap map)
 *  - ConfigLoader.loadVehicles(String path, CityMap map)
 *  - ConfigLoader.loadAll(String mapPath, String routesPath, String vehiclesPath)
 *
 * Convention: Position(x, y) where x = column and y = row. Each test writes its own JSON files
 * into a temporary directory that JUnit creates and deletes automatically.
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new ConfigLoader()
 *  - loadMap returns a CityMap with getWidth(), getHeight() and getCellType(x, y).
 *  - loadRoutes returns the project's own LinkedList<Route>; Route has getOrigin(), getDestination(), getDistance().
 *  - loadVehicles returns the project's own LinkedList<Vehicle>.
 *  - loadAll returns a SimulationConfig with getMap(), getRoutes() and getVehicles().
 *  - JSON format of routes.json:   {"routes":[{"from":{"x":0,"y":0},"to":{"x":1,"y":0},"distance":1.0}]}
 *  - JSON format of vehicles.json: {"vehicles":[{"id":"VEH-1","type":"PATROL","x":0,"y":0}]}
 *  - InvalidConfigurationException is unchecked (extends RuntimeException).
 */
class ConfigLoaderTest {

    @TempDir
    File tempDir;

    private final ConfigLoader loader = new ConfigLoader();

    // ---------- Scenarios and helpers ----------

    private static final String MAP_3X3_OPEN = "{\"grid\": [[0,0,0],[0,0,0],[0,0,0]]}";
    private static final String MAP_A = "{\"grid\": [[0,0,0],[1,1,0],[0,0,0]]}";
    private static final String VEHICLE_PATROL_AND_AMBULANCE =
            "{\"vehicles\":[{\"id\":\"VEH-1\",\"type\":\"PATROL\",\"x\":0,\"y\":0},"
                    + "{\"id\":\"VEH-2\",\"type\":\"AMBULANCE\",\"x\":2,\"y\":2}]}";
    private static final String ROUTE_0_0_TO_1_0 =
            "{\"routes\":[{\"from\":{\"x\":0,\"y\":0},\"to\":{\"x\":1,\"y\":0},\"distance\":1.0}]}";

    /** Writes a JSON file into the temporary directory and returns its path. */
    private String writeJson(String fileName, String content) throws IOException {
        File file = new File(tempDir, fileName);
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(content);
        }
        return file.getAbsolutePath();
    }

    private CityMap openMap3x3() {
        return new CityMap(new int[][]{{0, 0, 0}, {0, 0, 0}, {0, 0, 0}});
    }

    private CityMap mapA() {
        return new CityMap(new int[][]{{0, 0, 0}, {1, 1, 0}, {0, 0, 0}});
    }

    // ---------- loadMap(String path) ----------

    @Test
    void loadMap_validJson_producesExpectedMap() throws IOException {
        // Arrange
        String path = writeJson("map.json", MAP_A);

        // Act
        CityMap map = loader.loadMap(path);

        // Assert
        assertEquals(3, map.getHeight());
        assertEquals(3, map.getWidth());
        assertEquals(CellType.OBSTACLE, map.getCellType(0, 1));
        assertEquals(CellType.ROAD, map.getCellType(2, 1));
    }

    @Test
    void loadMap_nonExistentFile_throwsAndMessageContainsFileName() {
        // Arrange
        String path = new File(tempDir, "missing_map.json").getAbsolutePath();

        // Act
        InvalidConfigurationException ex =
                assertThrows(InvalidConfigurationException.class, () -> loader.loadMap(path));

        // Assert
        assertTrue(ex.getMessage().contains("missing_map.json"));
    }

    @Test
    void loadMap_malformedJson_throwsInvalidConfigurationException() throws IOException {
        // Arrange: truncated content
        String path = writeJson("map.json", "{\"grid\": [[0,0,");

        // Act + Assert
        assertThrows(InvalidConfigurationException.class, () -> loader.loadMap(path));
    }

    @Test
    void loadMap_missingGridField_throwsInvalidConfigurationException() throws IOException {
        // Arrange
        String path = writeJson("map.json", "{\"filas\": 3}");

        // Act + Assert
        assertThrows(InvalidConfigurationException.class, () -> loader.loadMap(path));
    }

    @Test
    void loadMap_nonRectangularGrid_throwsInvalidConfigurationException() throws IOException {
        // Arrange
        String path = writeJson("map.json", "{\"grid\": [[0,0,0],[0,0]]}");

        // Act + Assert
        assertThrows(InvalidConfigurationException.class, () -> loader.loadMap(path));
    }

    @Test
    void loadMap_codeOutOfRange_throwsInvalidConfigurationException() throws IOException {
        // Arrange: code 9 is outside 0-4
        String path = writeJson("map.json", "{\"grid\": [[0,9],[0,0]]}");

        // Act + Assert
        assertThrows(InvalidConfigurationException.class, () -> loader.loadMap(path));
    }

    // ---------- loadRoutes(String path, CityMap map) ----------

    @Test
    void loadRoutes_validJson_loadsConnectionsWithDistances() throws IOException {
        // Arrange: 3x3 map without obstacles, one connection (0,0) -> (1,0) with distance 1.0
        CityMap map = openMap3x3();
        String path = writeJson("routes.json", ROUTE_0_0_TO_1_0);

        // Act
        LinkedList<Route> routes = loader.loadRoutes(path, map);

        // Assert
        assertEquals(1, routes.size());
        Route route = routes.getFirst();
        assertEquals(new Position(0, 0), route.getOrigin());
        assertEquals(new Position(1, 0), route.getDestination());
        assertEquals(1.0, route.getDistance(), 1e-9);
    }

    @Test
    void loadRoutes_routeToNonExistentZone_throwsInvalidConfigurationException() throws IOException {
        // Arrange: (9,9) is outside the 3x3 map
        CityMap map = openMap3x3();
        String path = writeJson("routes.json",
                "{\"routes\":[{\"from\":{\"x\":0,\"y\":0},\"to\":{\"x\":9,\"y\":9},\"distance\":1.0}]}");

        // Act + Assert
        assertThrows(InvalidConfigurationException.class, () -> loader.loadRoutes(path, map));
    }

    @Test
    void loadRoutes_nonPositiveDistance_throwsInvalidConfigurationException() throws IOException {
        // Arrange: distance 0
        CityMap map = openMap3x3();
        String path = writeJson("routes.json",
                "{\"routes\":[{\"from\":{\"x\":0,\"y\":0},\"to\":{\"x\":1,\"y\":0},\"distance\":0}]}");

        // Act + Assert
        assertThrows(InvalidConfigurationException.class, () -> loader.loadRoutes(path, map));
    }

    // ---------- loadVehicles(String path, CityMap map) ----------

    @Test
    void loadVehicles_validJson_loadsAvailableVehiclesWithoutIncident() throws IOException {
        // Arrange: VEH-1 (PATROL, (0,0)) and VEH-2 (AMBULANCE, (2,2))
        CityMap map = openMap3x3();
        String path = writeJson("vehicles.json", VEHICLE_PATROL_AND_AMBULANCE);

        // Act
        LinkedList<Vehicle> vehicles = loader.loadVehicles(path, map);

        // Assert
        assertEquals(2, vehicles.size());
        assertEquals(VehicleType.PATROL, vehicles.get(0).getType());
        assertEquals(VehicleType.AMBULANCE, vehicles.get(1).getType());
        for (Vehicle v : vehicles) {
            assertEquals(VehicleStatus.AVAILABLE, v.getStatus());
            assertNull(v.getAssignedIncidentId());
        }
    }

    @Test
    void loadVehicles_duplicateIds_throwsInvalidConfigurationException() throws IOException {
        // Arrange: two vehicles with id "VEH-1"
        CityMap map = openMap3x3();
        String path = writeJson("vehicles.json",
                "{\"vehicles\":[{\"id\":\"VEH-1\",\"type\":\"PATROL\",\"x\":0,\"y\":0},"
                        + "{\"id\":\"VEH-1\",\"type\":\"AMBULANCE\",\"x\":1,\"y\":1}]}");

        // Act + Assert
        assertThrows(InvalidConfigurationException.class, () -> loader.loadVehicles(path, map));
    }

    @Test
    void loadVehicles_unknownType_throwsInvalidConfigurationException() throws IOException {
        // Arrange: type "TANK" does not exist
        CityMap map = openMap3x3();
        String path = writeJson("vehicles.json",
                "{\"vehicles\":[{\"id\":\"VEH-1\",\"type\":\"TANK\",\"x\":0,\"y\":0}]}");

        // Act + Assert
        assertThrows(InvalidConfigurationException.class, () -> loader.loadVehicles(path, map));
    }

    @Test
    void loadVehicles_positionOnObstacleOrOutsideMap_throwsInvalidConfigurationException() throws IOException {
        // Arrange: map A; one file with a vehicle on obstacle (1,1) and another with (8,8)
        CityMap map = mapA();
        String onObstacle = writeJson("vehicles_obstacle.json",
                "{\"vehicles\":[{\"id\":\"VEH-1\",\"type\":\"PATROL\",\"x\":1,\"y\":1}]}");
        String outside = writeJson("vehicles_outside.json",
                "{\"vehicles\":[{\"id\":\"VEH-1\",\"type\":\"PATROL\",\"x\":8,\"y\":8}]}");

        // Act + Assert
        assertThrows(InvalidConfigurationException.class, () -> loader.loadVehicles(onObstacle, map));
        assertThrows(InvalidConfigurationException.class, () -> loader.loadVehicles(outside, map));
    }

    // ---------- loadAll(String mapPath, String routesPath, String vehiclesPath) ----------

    @Test
    void loadAll_threeValidFiles_returnsCompleteConfiguration() throws IOException {
        // Arrange
        String mapPath = writeJson("map.json", MAP_3X3_OPEN);
        String routesPath = writeJson("routes.json", ROUTE_0_0_TO_1_0);
        String vehiclesPath = writeJson("vehicles.json", VEHICLE_PATROL_AND_AMBULANCE);

        // Act
        SimulationConfig config = loader.loadAll(mapPath, routesPath, vehiclesPath);

        // Assert
        assertNotNull(config);
        assertNotNull(config.getMap());
        assertNotNull(config.getRoutes());
        assertNotNull(config.getVehicles());
    }

    @Test
    void loadAll_oneInvalidFile_rejectsWholeLoadAndNamesTheFile() throws IOException {
        // Arrange: valid map and routes, but vehicles.json does not exist
        String mapPath = writeJson("map.json", MAP_3X3_OPEN);
        String routesPath = writeJson("routes.json", ROUTE_0_0_TO_1_0);
        String vehiclesPath = new File(tempDir, "vehicles.json").getAbsolutePath();

        // Act: assertThrows also guarantees that no partial configuration is returned
        InvalidConfigurationException ex = assertThrows(InvalidConfigurationException.class,
                () -> loader.loadAll(mapPath, routesPath, vehiclesPath));

        // Assert
        assertTrue(ex.getMessage().contains("vehicles.json"));
    }
}
