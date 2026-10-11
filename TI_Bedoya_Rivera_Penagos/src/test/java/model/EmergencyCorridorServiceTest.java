package model;

import exceptions.InvalidMapException;
import org.junit.jupiter.api.Test;

import model.structures.LinkedList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-12 - Visualize emergency corridors.
 * Methods under test:
 *  - EmergencyCorridorService.getEmergencyCorridors() / getCorridorCost()
 *  - EmergencyCorridorService.setLayerVisible(boolean) / isLayerVisible()
 *
 * Convention: Position(x, y) where x = column and y = row. Matrices are written row by row.
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new CityMap(int[][] grid)                          : every road has base distance 1.0 (0 = road, 1 = obstacle).
 *  - CityMap.applyCongestion(Position a, Position b, double factor) : multiplies the weight of road a-b by factor.
 *  - new EmergencyCorridorService(CityMap map)
 *  - getEmergencyCorridors() returns the project's own LinkedList<Road>; Road has getOrigin() and getDestination() (Position).
 *  - getCorridorCost() returns double.
 *  - InvalidMapException is unchecked (extends RuntimeException).
 */
class EmergencyCorridorServiceTest {

    private static final double DELTA = 1e-9;

    private EmergencyCorridorService service;
    private CityMap map;

    // ---------- Scenarios ----------

    /** 2 rows x 2 columns, no obstacles; the 4 roads have base distance 1.0. */
    private void setupStageOpen2x2() {
        int[][] grid = {
                {0, 0},
                {0, 0}
        };
        map = new CityMap(grid);
        service = new EmergencyCorridorService(map);
    }

    /** Map B, 3 rows x 3 columns: column x = 1 is completely blocked (disconnected map). */
    private void setupStageB() {
        int[][] grid = {
                {0, 1, 0},
                {0, 1, 0},
                {0, 1, 0}
        };
        map = new CityMap(grid);
        service = new EmergencyCorridorService(map);
    }

    // ---------- getEmergencyCorridors() / getCorridorCost() ----------

    @Test
    void getEmergencyCorridors_open2x2Map_returnsThreeRoadsConnectingAllVertices() {
        // Arrange
        setupStageOpen2x2();

        // Act
        LinkedList<Road> corridors = service.getEmergencyCorridors();
        double cost = service.getCorridorCost();

        // Assert (which roads are chosen is not checked: the minimum tree is not unique)
        assertEquals(3, corridors.size());
        assertEquals(3.0, cost, DELTA);
        assertTrue(connectsAllVertices(corridors, 4));
    }

    @Test
    void getCorridorCost_congestedRoad_costIsStillBaseDistance() {
        // Arrange: same map, one road weight multiplied by 5
        setupStageOpen2x2();
        map.applyCongestion(new Position(0, 0), new Position(1, 0), 5.0);

        // Act
        double cost = service.getCorridorCost();

        // Assert: corridors use base distances, so congestion is ignored
        assertEquals(3.0, cost, DELTA);
    }

    @Test
    void getEmergencyCorridors_disconnectedMap_throwsInvalidMapException() {
        // Arrange
        setupStageB();

        // Act + Assert
        assertThrows(InvalidMapException.class, () -> service.getEmergencyCorridors());
    }

    // ---------- setLayerVisible(boolean) / isLayerVisible() ----------

    @Test
    void setLayerVisible_true_layerBecomesVisible() {
        // Arrange: layer hidden by default
        setupStageOpen2x2();
        assertFalse(service.isLayerVisible());

        // Act
        service.setLayerVisible(true);

        // Assert
        assertTrue(service.isLayerVisible());
    }

    @Test
    void setLayerVisible_false_layerBecomesHidden() {
        // Arrange: layer visible
        setupStageOpen2x2();
        service.setLayerVisible(true);

        // Act
        service.setLayerVisible(false);

        // Assert
        assertFalse(service.isLayerVisible());
    }

    @Test
    void setLayerVisible_disconnectedMap_throwsInvalidMapExceptionAndLayerStaysHidden() {
        // Arrange
        setupStageB();

        // Act + Assert
        assertThrows(InvalidMapException.class, () -> service.setLayerVisible(true));
        assertFalse(service.isLayerVisible());
    }

    // ---------- Helpers ----------

    /**
     * Returns true if the given roads form a single connected component over the given number of vertices.
     * Uses only the project's own LinkedList (no java.util). Position must implement equals().
     */
    private boolean connectsAllVertices(LinkedList<Road> roads, int vertexCount) {
        LinkedList<Position> positions = new LinkedList<>();
        for (Road r : roads) {
            if (!positions.contains(r.getOrigin())) positions.addLast(r.getOrigin());
            if (!positions.contains(r.getDestination())) positions.addLast(r.getDestination());
        }
        if (positions.size() != vertexCount) {
            return false;
        }
        LinkedList<Position> visited = new LinkedList<>();
        LinkedList<Position> pending = new LinkedList<>();
        visited.addLast(positions.getFirst());
        pending.addLast(positions.getFirst());
        while (!pending.isEmpty()) {
            Position current = pending.removeFirst();
            for (Road r : roads) {
                Position next = null;
                if (r.getOrigin().equals(current)) next = r.getDestination();
                else if (r.getDestination().equals(current)) next = r.getOrigin();
                if (next != null && !visited.contains(next)) {
                    visited.addLast(next);
                    pending.addLast(next);
                }
            }
        }
        return visited.size() == vertexCount;
    }
}


