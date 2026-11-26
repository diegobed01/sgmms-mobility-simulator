package model;

import exceptions.InvalidConfigurationException;
import exceptions.InvalidMapException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CyED RF30 at load time: ConfigLoader.loadAll builds the city graph from the map and the routes and
 * validates with BFS that every zone is reachable from the Monitoring Center.
 * <p>map.json may give the Monitoring Center with {@code "center": {"x":..,"y":..}}; without it the
 * center is the first walkable cell (row by row).</p>
 */
class ConfigNetworkValidationTest {

    @TempDir
    Path dir;

    private final ConfigLoader loader = new ConfigLoader();

    private String write(String name, String json) throws IOException {
        Path file = dir.resolve(name);
        Files.writeString(file, json, StandardCharsets.UTF_8);
        return file.toString();
    }

    private static final String NO_ROUTES = "{\"routes\": []}";
    private static final String ONE_PATROL = "{\"vehicles\": [{\"id\":\"PAT-1\",\"type\":\"PATROL\",\"x\":0,\"y\":0}]}";

    /** Column x = 1 is a wall: the right column is cut off. */
    private static final String SPLIT_MAP = "{\"grid\": [[0,1,0],[0,1,0],[0,1,0]]}";

    @Test
    void loadAll_connectedMap_buildsTheNetworkWithDefaultCenter() throws IOException {
        SimulationConfig config = loader.loadAll(write("map.json", "{\"grid\": [[1,0],[0,0]]}"),
                write("routes.json", NO_ROUTES), write("vehicles.json",
                        "{\"vehicles\": [{\"id\":\"PAT-1\",\"type\":\"PATROL\",\"x\":1,\"y\":1}]}"));

        assertNotNull(config.getNetwork());
        assertEquals(new Position(1, 0), config.getMonitoringCenter()); // first walkable cell
        assertTrue(config.getNetwork().isConnected());
        assertEquals(100.0, config.getNetwork().getCoveragePercentage(), 1e-9);
    }

    @Test
    void loadAll_centerInTheMapFile_isUsed() throws IOException {
        SimulationConfig config = loader.loadAll(
                write("map.json", "{\"grid\": [[0,0],[0,0]], \"center\": {\"x\":1,\"y\":1}}"),
                write("routes.json", NO_ROUTES), write("vehicles.json", ONE_PATROL));

        assertEquals(new Position(1, 1), config.getMonitoringCenter());
        assertEquals(new Position(1, 1), config.getNetwork().getMonitoringCenter());
    }

    @Test
    void loadAll_unreachableZones_throwsInvalidMapNamingTheVertices() throws IOException {
        String map = write("map.json", SPLIT_MAP);
        String routes = write("routes.json", NO_ROUTES);
        String vehicles = write("vehicles.json", ONE_PATROL);

        InvalidMapException ex = assertThrows(InvalidMapException.class, () -> loader.loadAll(map, routes, vehicles));

        assertTrue(ex.getMessage().contains("(2,0)"), ex.getMessage());
        assertTrue(ex.getMessage().contains("(2,2)"), ex.getMessage());
    }

    @Test
    void loadAll_routeOverTheWall_isRejected() throws IOException {
        // limit: a long segment (0,1)-(2,1) that crosses the wall would let the vehicles drive over it
        String map = write("map.json", SPLIT_MAP);
        String routes = write("routes.json",
                "{\"routes\": [{\"from\":{\"x\":0,\"y\":1}, \"to\":{\"x\":2,\"y\":1}, \"distance\":3.0}]}");
        String vehicles = write("vehicles.json", ONE_PATROL);

        InvalidMapException ex = assertThrows(InvalidMapException.class, () -> loader.loadAll(map, routes, vehicles));

        assertTrue(ex.getMessage().contains("(0,1) -> (2,1)"), ex.getMessage());
    }

    @Test
    void loadAll_centerOnAnObstacle_throwsInvalidConfigurationNamingTheMapFile() throws IOException {
        String map = write("map.json", "{\"grid\": [[0,1],[0,0]], \"center\": {\"x\":1,\"y\":0}}");
        String routes = write("routes.json", NO_ROUTES);
        String vehicles = write("vehicles.json", ONE_PATROL);

        InvalidConfigurationException ex = assertThrows(InvalidConfigurationException.class,
                () -> loader.loadAll(map, routes, vehicles));

        assertTrue(ex.getMessage().contains("map.json"), ex.getMessage());
    }

    @Test
    void loadAll_centerMalformed_throwsInvalidConfiguration() throws IOException {
        String map = write("map.json", "{\"grid\": [[0,0]], \"center\": {\"x\":\"a\"}}");
        String routes = write("routes.json", NO_ROUTES);
        String vehicles = write("vehicles.json", ONE_PATROL);

        assertThrows(InvalidConfigurationException.class, () -> loader.loadAll(map, routes, vehicles));
    }
}
