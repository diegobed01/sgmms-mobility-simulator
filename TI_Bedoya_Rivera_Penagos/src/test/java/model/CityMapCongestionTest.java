package model;

import exceptions.InvalidMapException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CityMap.applyCongestion: congestion stored on the map is applied to the weights of the road network
 * (RF29 weights used by Dijkstra in RF32).
 * <p>Stage: 2x2 open map. (0,0)-(1,0) and (0,0)-(0,1) are roads; (0,0)-(1,1) is not (diagonal).</p>
 */
class CityMapCongestionTest {

    private static final double DELTA = 1e-9;
    private static final Position A = new Position(0, 0);
    private static final Position B = new Position(1, 0);

    private CityMap map;

    @BeforeEach
    void setUp() {
        map = new CityMap(new int[][]{{0, 0}, {0, 0}});
    }

    @Test
    void getCongestionFactor_byDefault_isOne() {
        assertEquals(1.0, map.getCongestionFactor(A, B), DELTA);
    }

    @Test
    void applyCongestion_twice_multipliesTheFactors() {
        map.applyCongestion(A, B, 2.0);
        map.applyCongestion(B, A, 3.0); // same road, other direction

        assertEquals(6.0, map.getCongestionFactor(A, B), DELTA);
    }

    @Test
    void applyCongestion_isUsedByTheRoadNetwork() {
        map.applyCongestion(A, B, 5.0);

        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(map, A);

        assertEquals(5.0, network.findRoad(A, B).getWeight(), DELTA);
        assertEquals(1.0, network.findRoad(A, B).getBaseDistance(), DELTA);
        // Dijkstra avoids it: A -> (0,1) -> (1,1) -> B costs 3
        assertEquals(3.0, network.findLeastCostRoute(A, B).getCost(), DELTA);
    }

    @Test
    void applyCongestion_cellsNotAdjacent_throwsInvalidMap() {
        assertThrows(InvalidMapException.class, () -> map.applyCongestion(A, new Position(1, 1), 2.0));
    }

    @Test
    void applyCongestion_obstacleOrOutside_throwsInvalidMap() {
        CityMap walled = new CityMap(new int[][]{{0, 1}});
        assertThrows(InvalidMapException.class, () -> walled.applyCongestion(A, B, 2.0));
        assertThrows(InvalidMapException.class, () -> map.applyCongestion(A, new Position(-1, 0), 2.0));
        assertThrows(InvalidMapException.class, () -> map.applyCongestion(null, B, 2.0));
    }

    @Test
    void applyCongestion_factorNotPositive_throwsAndKeepsTheFactor() {
        assertThrows(InvalidMapException.class, () -> map.applyCongestion(A, B, 0.0));
        assertThrows(InvalidMapException.class, () -> map.applyCongestion(A, B, -2.0));
        assertThrows(InvalidMapException.class, () -> map.applyCongestion(A, B, Double.NaN));
        assertEquals(1.0, map.getCongestionFactor(A, B), DELTA);
    }
}
