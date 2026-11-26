package model;

import exceptions.InvalidMapException;
import exceptions.InvalidPositionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CyED RF33: response-time matrix precomputed with Floyd-Warshall and recomputed when the network changes.
 * <p>Stage "walled map" (same as {@link DispatchRoutingTest}); Monitoring Center at (0,0):</p>
 * <pre>
 *        x=0 1 2 3 4
 *   y=0    C 0 0 0 0
 *   y=1    0 1 1 1 0
 *   y=2    0 1 Z 1 0      Z = (2,2): only reachable through (2,4)
 *   y=3    0 1 0 1 0
 *   y=4    0 0 0 0 0
 * </pre>
 */
class ResponseTimeMatrixTest {

    private static final double DELTA = 1e-9;
    private static final Position CENTER = new Position(0, 0);
    private static final Position Z = new Position(2, 2);

    private CityMap map;
    private RoadNetworkAnalyzer network;
    private ResponseTimeMatrix matrix;

    @BeforeEach
    void setUp() {
        map = new CityMap(new int[][]{
                {0, 0, 0, 0, 0},
                {0, 1, 1, 1, 0},
                {0, 1, 0, 1, 0},
                {0, 1, 0, 1, 0},
                {0, 0, 0, 0, 0}
        });
        network = new RoadNetworkAnalyzer(map, CENTER);
        matrix = new ResponseTimeMatrix(network);
    }

    // ------------------------------------------------------------ standard

    @Test
    void getResponseTime_zoneBehindTheWall_followsTheGraphNotTheStraightLine() {
        // (0,0) down to (0,4) = 4, right to (2,4) = 2, up to (2,2) = 2
        assertEquals(8.0, matrix.getDistance(CENTER, Z), DELTA);
        assertEquals(8.0 / ResponseTimeMatrix.RESPONSE_SPEED, matrix.getResponseTime(Z), DELTA);
    }

    @Test
    void getDistance_everyPair_equalsDijkstra() {
        // regression: Floyd-Warshall and Dijkstra must agree on every pair
        for (Position from : network.getGraph().getVertices()) {
            for (Position to : network.getGraph().getVertices()) {
                assertEquals(network.findLeastCostRoute(from, to).getCost(), matrix.getDistance(from, to), DELTA,
                        from + " -> " + to);
            }
        }
    }

    @Test
    void getResponseTime_centerItself_isZero() {
        assertEquals(0.0, matrix.getResponseTime(CENTER), DELTA);
    }

    // ------------------------------------------------------------ recomputation on topology change

    @Test
    void getDistance_repeatedQueries_doNotRecompute() {
        for (int i = 0; i < 50; i++) {
            matrix.getDistance(CENTER, Z);
        }

        assertEquals(1, matrix.getRecomputations());
    }

    @Test
    void blockRoad_matrixIsRecomputedOnceAndUsesTheDetour() {
        matrix.getDistance(CENTER, Z);

        network.blockRoad(new Position(0, 1), new Position(0, 2)); // left side closed
        double detour = matrix.getDistance(CENTER, Z);
        matrix.getDistance(CENTER, Z);

        // (0,0) -> (4,0) = 4, -> (4,4) = 4, -> (2,4) = 2, -> (2,2) = 2
        assertEquals(12.0, detour, DELTA);
        assertEquals(2, matrix.getRecomputations());
    }

    @Test
    void unblockRoad_restoresThePreviousDistance() {
        network.blockRoad(new Position(0, 1), new Position(0, 2));
        assertEquals(12.0, matrix.getDistance(CENTER, Z), DELTA);

        network.unblockRoad(new Position(0, 1), new Position(0, 2));

        assertEquals(8.0, matrix.getDistance(CENTER, Z), DELTA);
    }

    @Test
    void congestionChange_isAlsoReflected() {
        network.setCongestionFactor(new Position(2, 4), new Position(2, 3), 4.0);

        assertEquals(11.0, matrix.getDistance(CENTER, Z), DELTA);
    }

    // ------------------------------------------------------------ limit and error cases

    @Test
    void getResponseTime_isolatedZone_isInfinite() {
        network.blockRoad(new Position(2, 3), new Position(2, 4));

        assertTrue(Double.isInfinite(matrix.getResponseTime(Z)));
    }

    @Test
    void getDistance_obstacleOrOutside_throwsInvalidPosition() {
        assertThrows(InvalidPositionException.class, () -> matrix.getDistance(CENTER, new Position(1, 1)));
        assertThrows(InvalidPositionException.class, () -> matrix.getResponseTime(new Position(9, 9)));
        assertThrows(InvalidPositionException.class, () -> matrix.getResponseTime(null));
    }

    @Test
    void constructor_nullNetwork_throwsInvalidMap() {
        assertThrows(InvalidMapException.class, () -> new ResponseTimeMatrix(null));
    }

    @Test
    void singleCellMap_onlyPairIsZero() {
        RoadNetworkAnalyzer single = new RoadNetworkAnalyzer(new CityMap(new int[][]{{0}}), new Position(0, 0));
        ResponseTimeMatrix one = new ResponseTimeMatrix(single);

        assertEquals(0.0, one.getResponseTime(new Position(0, 0)), DELTA);
    }
}
