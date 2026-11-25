package model;

import exceptions.InvalidMapException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import model.structures.LinkedList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CyED RF34: emergency corridors = minimum spanning tree of the road network on base distances,
 * computed with Prim (custom min-heap) and with Kruskal (custom Union-Find).
 * <p>Stage "weighted 3x2" (no obstacles). Base distances set with the routes file:</p>
 * <pre>
 *   (0,0) --1-- (1,0) --4-- (2,0)
 *     |           |           |
 *     5           1           2
 *     |           |           |
 *   (0,1) --2-- (1,1) --3-- (2,1)
 * </pre>
 * The MST takes 1, 1, 2, 2, 3 (total 9) and leaves out 4 and 5.
 */
class EmergencyCorridorGraphTest {

    private static final double DELTA = 1e-9;

    private CityMap map;
    private RoadNetworkAnalyzer network;
    private EmergencyCorridorService service;

    private static Position p(int x, int y) {
        return new Position(x, y);
    }

    @BeforeEach
    void setUp() {
        map = new CityMap(new int[][]{
                {0, 0, 0},
                {0, 0, 0}
        });
        LinkedList<Route> routes = new LinkedList<>();
        routes.addLast(new Route(p(0, 0), p(1, 0), 1));
        routes.addLast(new Route(p(1, 0), p(2, 0), 4));
        routes.addLast(new Route(p(0, 1), p(1, 1), 2));
        routes.addLast(new Route(p(1, 1), p(2, 1), 3));
        routes.addLast(new Route(p(0, 0), p(0, 1), 5));
        routes.addLast(new Route(p(1, 0), p(1, 1), 1));
        routes.addLast(new Route(p(2, 0), p(2, 1), 2));
        network = new RoadNetworkAnalyzer(map, p(0, 0), routes);
        service = new EmergencyCorridorService(network);
    }

    private static boolean contains(LinkedList<Road> roads, Position a, Position b) {
        Road wanted = new Road(a, b);
        for (Road r : roads) {
            if (r.equals(wanted)) {
                return true;
            }
        }
        return false;
    }

    @Test
    void primAndKruskal_weightedNetwork_sameMinimumCost() {
        assertEquals(9.0, service.getPrimCost(), DELTA);
        assertEquals(9.0, service.getKruskalCost(), DELTA);
        assertEquals(9.0, service.getCorridorCost(), DELTA);
    }

    @Test
    void getEmergencyCorridors_weightedNetwork_leavesOutTheTwoExpensiveRoads() {
        LinkedList<Road> corridors = service.getEmergencyCorridors();

        assertEquals(5, corridors.size());
        assertFalse(contains(corridors, p(1, 0), p(2, 0)));
        assertFalse(contains(corridors, p(0, 0), p(0, 1)));
        assertTrue(contains(corridors, p(1, 1), p(2, 1)));
    }

    @Test
    void primAndKruskal_sameRoadsWhenThereAreNoTies() {
        LinkedList<Road> prim = service.getPrimCorridors();
        LinkedList<Road> kruskal = service.getKruskalCorridors();

        assertEquals(prim.size(), kruskal.size());
        for (Road r : prim) {
            assertTrue(contains(kruskal, r.getFrom(), r.getTo()), "Kruskal is missing " + r);
        }
    }

    @Test
    void getCorridorCost_congestion_isIgnored() {
        network.setCongestionFactor(p(0, 0), p(1, 0), 10.0);

        assertEquals(9.0, service.getCorridorCost(), DELTA);
        assertTrue(contains(service.getEmergencyCorridors(), p(0, 0), p(1, 0)));
    }

    @Test
    void blockRoad_corridorsAreRecomputedWithoutIt() {
        network.blockRoad(p(1, 0), p(1, 1)); // a corridor of cost 1

        // now 1 + 2 + 2 + 3 + 4 = 12 (the road of cost 4 replaces the blocked one)
        assertEquals(12.0, service.getPrimCost(), DELTA);
        assertEquals(12.0, service.getKruskalCost(), DELTA);
        assertFalse(contains(service.getEmergencyCorridors(), p(1, 0), p(1, 1)));
    }

    @Test
    void blockRoads_networkSplits_throwsInvalidMapAndLayerStaysHidden() {
        network.blockRoad(p(0, 0), p(1, 0));
        network.blockRoad(p(0, 0), p(0, 1)); // (0,0) is cut off

        assertThrows(InvalidMapException.class, () -> service.getEmergencyCorridors());
        assertThrows(InvalidMapException.class, () -> service.setLayerVisible(true));
        assertFalse(service.isLayerVisible());
    }

    @Test
    void tiedWeights_primAndKruskalStillAgreeOnCost() {
        // 3x3 open grid, every road 1: 9 vertices, MST cost 8 whatever roads are chosen
        EmergencyCorridorService grid = new EmergencyCorridorService(new CityMap(new int[3][3]));

        assertEquals(8.0, grid.getPrimCost(), DELTA);
        assertEquals(8.0, grid.getKruskalCost(), DELTA);
        assertEquals(8, grid.getEmergencyCorridors().size());
    }

    @Test
    void singleCell_noCorridorsAndCostZero() {
        EmergencyCorridorService single = new EmergencyCorridorService(new CityMap(new int[][]{{0}}));

        assertEquals(0, single.getEmergencyCorridors().size());
        assertEquals(0.0, single.getCorridorCost(), DELTA);
    }

    @Test
    void constructor_nullNetwork_throwsInvalidMap() {
        assertThrows(InvalidMapException.class, () -> new EmergencyCorridorService((RoadNetworkAnalyzer) null));
        assertThrows(InvalidMapException.class, () -> new EmergencyCorridorService((CityMap) null));
    }
}
