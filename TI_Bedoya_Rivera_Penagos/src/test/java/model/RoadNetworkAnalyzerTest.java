package model;

import exceptions.InvalidMapException;
import model.structures.IGraph;
import model.structures.LinkedList;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CyED Entrega 2 - RF29 (city graph), RF30 (connectivity and coverage with BFS) and RF31 (components
 * with blocked roads and risk points with DFS).
 *
 * Convention: Position(x, y) where x = column and y = row. Matrices are written row by row.
 *
 * Scenarios:
 *  - open3x3:  3x3 map without obstacles (9 vertices, 12 roads).
 *  - ring3x3:  3x3 map with an obstacle in the centre: the 8 cells form a single cycle (8 roads).
 *  - line1x4:  1 row of 4 cells: a path without cycles (3 roads).
 *  - island:   1 row {0,0,1,0}: the cell (3,0) cannot be reached from (0,0).
 */
class RoadNetworkAnalyzerTest {

    private static final double EPS = 1e-9;

    private static CityMap open3x3() {
        return new CityMap(new int[][]{{0, 0, 0}, {0, 0, 0}, {0, 0, 0}});
    }

    private static CityMap ring3x3() {
        return new CityMap(new int[][]{{0, 0, 0}, {0, 1, 0}, {0, 0, 0}});
    }

    private static CityMap line1x4() {
        return new CityMap(new int[][]{{0, 0, 0, 0}});
    }

    private static CityMap island() {
        return new CityMap(new int[][]{{0, 0, 1, 0}});
    }

    private static Position p(int x, int y) {
        return new Position(x, y);
    }

    private static Vehicle vehicle(String id, Position at, VehicleStatus status) {
        Vehicle v = new Vehicle(id, VehicleType.PATROL, at);
        v.setStatus(status);
        return v;
    }

    private static Incident incident(String id, Position at) {
        return new Incident(id, IncidentType.ROBBERY, at, Severity.HIGH, "Robo", 0,
                LocalDateTime.of(2026, 11, 24, 8, 0));
    }

    private static LinkedList<Position> route(Position... cells) {
        LinkedList<Position> list = new LinkedList<>();
        for (Position c : cells) {
            list.addLast(c);
        }
        return list;
    }

    // ------------------------------------------------------------ RF29: city graph

    @Test
    void rf29_everyWalkableCellIsAVertexAndEveryAdjacentPairAnEdge() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(ring3x3(), p(0, 0));

        IGraph<Position> list = network.getGraph();
        IGraph<Position> matrix = network.getMatrixGraph();

        assertEquals(8, list.vertexCount(), "the obstacle is not a vertex");
        assertEquals(8, list.edgeCount(), "the 8 cells of the ring are joined by 8 roads");
        assertFalse(list.containsVertex(p(1, 1)));
        assertEquals(list.vertexCount(), matrix.vertexCount(), "dual representation");
        assertEquals(list.edgeCount(), matrix.edgeCount(), "dual representation");
        assertEquals(1.0, list.getWeight(p(0, 0), p(1, 0)), EPS, "default base distance");
    }

    @Test
    void rf29_routesFromJsonSetTheBaseDistanceOfEachRoad() {
        LinkedList<Route> routes = new LinkedList<>();
        routes.addLast(new Route(p(0, 0), p(1, 0), 4.0));

        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(open3x3(), p(0, 0), routes);

        assertEquals(4.0, network.getGraph().getWeight(p(0, 0), p(1, 0)), EPS);
        assertEquals(4.0, network.getMatrixGraph().getWeight(p(1, 0), p(0, 0)), EPS);
    }

    @Test
    void rf29_routeBetweenNonAdjacentZonesAddsAnEdge() {
        LinkedList<Route> routes = new LinkedList<>();
        routes.addLast(new Route(p(0, 0), p(2, 0), 1.5));

        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(open3x3(), p(0, 0), routes);

        assertTrue(network.getGraph().hasEdge(p(0, 0), p(2, 0)));
        assertEquals(13, network.getGraph().edgeCount());
        assertEquals(1.5, network.findLeastCostRoute(p(0, 0), p(2, 0)).getCost(), EPS);
    }

    @Test
    void rf29_routeThatReferencesAMissingZoneIsRejected() {
        LinkedList<Route> routes = new LinkedList<>();
        routes.addLast(new Route(p(0, 0), p(1, 1), 2.0)); // (1,1) is the obstacle of the ring

        InvalidMapException ex = assertThrows(InvalidMapException.class,
                () -> new RoadNetworkAnalyzer(ring3x3(), p(0, 0), routes));
        assertTrue(ex.getMessage().contains("zona inexistente"));
    }

    @Test
    void rf29_weightIsBaseDistanceTimesCongestionInBothRepresentations() {
        LinkedList<Route> routes = new LinkedList<>();
        routes.addLast(new Route(p(0, 0), p(1, 0), 4.0));
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(open3x3(), p(0, 0), routes);

        network.setCongestionFactor(p(0, 0), p(1, 0), 2.0);

        assertEquals(8.0, network.getGraph().getWeight(p(0, 0), p(1, 0)), EPS);
        assertEquals(8.0, network.getMatrixGraph().getWeight(p(0, 0), p(1, 0)), EPS);
    }

    @Test
    void rf29_congestionGrowsWithTheVehiclesInTheZone() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(open3x3(), p(0, 0));
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        vehicles.addLast(vehicle("PAT-01", p(0, 0), VehicleStatus.AVAILABLE));
        vehicles.addLast(vehicle("PAT-02", p(2, 2), VehicleStatus.EN_ROUTE));

        network.updateCongestion(vehicles);

        // the whole 3x3 map is one zone with 2 vehicles: factor = 1 + 0.5 * 2 = 2
        double expected = 1 + RoadNetworkAnalyzer.CONGESTION_STEP * 2;
        assertEquals(expected, network.getGraph().getWeight(p(0, 0), p(1, 0)), EPS);
        assertEquals(expected, network.getMatrixGraph().getWeight(p(1, 1), p(1, 2)), EPS);

        network.updateCongestion(new LinkedList<>());
        assertEquals(1.0, network.getGraph().getWeight(p(0, 0), p(1, 0)), EPS, "no vehicles, no congestion");
    }

    // ------------------------------------------------------------ RF30: connectivity and coverage (BFS)

    @Test
    void rf30_connectedMapIsValidAndCoverageGivesHopsFromTheCentre() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(open3x3(), p(0, 0));

        assertDoesNotThrow(network::validateMap);
        assertTrue(network.isConnected());
        assertEquals(0, network.getHopsFromCenter(p(0, 0)));
        assertEquals(4, network.getHopsFromCenter(p(2, 2)));
        assertEquals(100.0, network.getCoveragePercentage(), EPS);
    }

    @Test
    void rf30_unreachableZoneIsRejectedNamingTheVertex() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(island(), p(0, 0));

        InvalidMapException ex = assertThrows(InvalidMapException.class, network::validateMap);
        assertTrue(ex.getMessage().contains("(3,0)"), ex.getMessage());
        assertFalse(network.isConnected());
    }

    @Test
    void rf30_coverageOfAMapWithAnUnreachableZone() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(island(), p(0, 0));

        assertEquals(-1, network.getHopsFromCenter(p(3, 0)));
        assertEquals(1, network.getHopsFromCenter(p(1, 0)));
        assertEquals(200.0 / 3, network.getCoveragePercentage(), EPS, "2 of the 3 zones are reachable");
    }

    // ------------------------------------------------------------ RF31a: components with blocked roads (DFS)

    @Test
    void rf31_blockingARoadSplitsTheMapAndUnblockingJoinsIt() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(line1x4(), p(0, 0));
        assertEquals(1, network.getComponents().size());

        network.blockRoad(p(1, 0), p(2, 0));
        assertTrue(network.isBlocked(p(2, 0), p(1, 0)));
        assertEquals(2, network.getComponents().size());
        assertFalse(network.findLeastCostRoute(p(0, 0), p(3, 0)).isReachable());

        network.unblockRoad(p(1, 0), p(2, 0));
        assertEquals(1, network.getComponents().size());
        assertTrue(network.findLeastCostRoute(p(0, 0), p(3, 0)).isReachable());
    }

    @Test
    void rf31_blockingAMissingRoadIsRejected() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(ring3x3(), p(0, 0));

        assertThrows(InvalidMapException.class, () -> network.blockRoad(p(0, 0), p(1, 1)));
    }

    @Test
    void rf31_incidentInAComponentWithoutAvailableVehiclesIsReported() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(line1x4(), p(0, 0));
        network.blockRoad(p(1, 0), p(2, 0)); // components {(0,0),(1,0)} and {(2,0),(3,0)}
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        vehicles.addLast(vehicle("PAT-01", p(0, 0), VehicleStatus.AVAILABLE));
        vehicles.addLast(vehicle("PAT-02", p(2, 0), VehicleStatus.EN_ROUTE)); // busy: does not count
        LinkedList<Incident> incidents = new LinkedList<>();
        Incident reachable = incident("INC-1", p(1, 0));
        Incident isolated = incident("INC-2", p(3, 0));
        incidents.addLast(reachable);
        incidents.addLast(isolated);

        LinkedList<Incident> result = network.findIsolatedIncidents(incidents, vehicles);

        assertEquals(1, result.size());
        assertSame(isolated, result.getFirst());
    }

    // ------------------------------------------------------------ RF31b: cycles and risk points (DFS)

    @Test
    void rf31_detectsWhetherTheRoadNetworkHasCycles() {
        assertTrue(new RoadNetworkAnalyzer(ring3x3(), p(0, 0)).hasCycles());
        assertFalse(new RoadNetworkAnalyzer(line1x4(), p(0, 0)).hasCycles());
    }

    @Test
    void rf31_cellOnACycleWhereTwoMovingRoutesConvergeIsARiskPoint() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(ring3x3(), p(0, 0));
        Vehicle a = vehicle("PAT-01", p(0, 0), VehicleStatus.EN_ROUTE);
        a.setPlannedRoute(route(p(0, 0), p(1, 0), p(2, 0)));
        Vehicle b = vehicle("AMB-01", p(2, 2), VehicleStatus.EN_ROUTE);
        b.setPlannedRoute(route(p(2, 2), p(2, 1), p(2, 0)));
        Vehicle parked = vehicle("BOM-01", p(0, 2), VehicleStatus.AVAILABLE);
        parked.setPlannedRoute(route(p(0, 2), p(0, 1), p(0, 0)));
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        vehicles.addLast(a);
        vehicles.addLast(b);
        vehicles.addLast(parked);

        LinkedList<Position> risk = network.findRiskPoints(vehicles);

        assertEquals(1, risk.size(), "only (2,0) is shared by two moving routes");
        assertEquals(p(2, 0), risk.getFirst());
    }

    @Test
    void rf31_sharedCellOutsideAnyCycleIsNotARiskPoint() {
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(line1x4(), p(0, 0));
        Vehicle a = vehicle("PAT-01", p(0, 0), VehicleStatus.EN_ROUTE);
        a.setPlannedRoute(route(p(0, 0), p(1, 0), p(2, 0)));
        Vehicle b = vehicle("AMB-01", p(3, 0), VehicleStatus.EN_ROUTE);
        b.setPlannedRoute(route(p(3, 0), p(2, 0)));
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        vehicles.addLast(a);
        vehicles.addLast(b);

        assertEquals(0, network.findRiskPoints(vehicles).size());
    }

    @Test
    void rf31_accidentDetectorTreatsRiskPointsAsCriticalCrossings() {
        // ring of ROAD cells (code 0, not MAIN_ROAD): two routes reach (2,0) at step 2
        CityMap map = ring3x3();
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(map, p(0, 0));
        Vehicle a = vehicle("PAT-01", p(0, 0), VehicleStatus.EN_ROUTE);
        a.setPlannedRoute(route(p(0, 0), p(1, 0), p(2, 0)));
        Vehicle b = vehicle("AMB-01", p(2, 2), VehicleStatus.EN_ROUTE);
        b.setPlannedRoute(route(p(2, 2), p(2, 1), p(2, 0)));
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        vehicles.addLast(a);
        vehicles.addLast(b);

        LinkedList<AccidentReport> withGraph = new AccidentDetector(map, 10, network).detect(vehicles);
        LinkedList<AccidentReport> withoutGraph = new AccidentDetector(map, 10).detect(vehicles);

        assertEquals(1, withGraph.size());
        assertEquals(AccidentCriterion.RISKY_ROUTE_CROSSING, withGraph.getFirst().getCriterion());
        assertEquals(p(2, 0), withGraph.getFirst().getPosition());
        assertEquals(0, withoutGraph.size(), "without the graph only MAIN_ROAD cells are critical");
    }
}
