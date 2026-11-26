package model;

import exceptions.InvalidAssignmentException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import model.structures.LinkedList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CyED RF32 and RF33(b): dispatch routes computed with Dijkstra and vehicle suggestion refined with the
 * Floyd-Warshall matrix.
 * <p>Stage "walled map" (5x5, 1 = obstacle). The cells (2,2) and (2,3) are only reachable from below,
 * through (2,4), so the Manhattan distance and the graph distance disagree:</p>
 * <pre>
 *        x=0 1 2 3 4
 *   y=0    0 0 0 0 0      AMB-FAR  at (2,0): Manhattan 2, graph distance 10
 *   y=1    0 1 1 1 0      AMB-NEAR at (0,4): Manhattan 4, graph distance  4
 *   y=2    0 1 0 1 0      incident at (2,2)
 *   y=3    0 1 0 1 0
 *   y=4    0 0 0 0 0
 * </pre>
 * Every road has base distance 1 and no congestion.
 */
class DispatchRoutingTest {

    private static final double DELTA = 1e-9;
    private static final Position INCIDENT = new Position(2, 2);

    private CityMap map;
    private SimulationClock clock;
    private VehicleManager vehicles;
    private IncidentManager incidents;
    private DispatchManager dispatch;
    private RoadNetworkAnalyzer network;

    @BeforeEach
    void setUp() {
        map = new CityMap(new int[][]{
                {0, 0, 0, 0, 0},
                {0, 1, 1, 1, 0},
                {0, 1, 0, 1, 0},
                {0, 1, 0, 1, 0},
                {0, 0, 0, 0, 0}
        });
        clock = new SimulationClock();
        vehicles = new VehicleManager(map);
        incidents = new IncidentManager(map, clock, vehicles);
        dispatch = new DispatchManager(incidents, vehicles);
        network = new RoadNetworkAnalyzer(map, new Position(0, 0));

        vehicles.registerVehicle("AMB-FAR", VehicleType.AMBULANCE, new Position(2, 0));
        vehicles.registerVehicle("AMB-NEAR", VehicleType.AMBULANCE, new Position(0, 4));
    }

    private Incident accident() {
        return incidents.registerIncident(IncidentType.ACCIDENT, INCIDENT, Severity.HIGH, "choque");
    }

    // ------------------------------------------------------------ RF33(b): candidate by graph distance

    @Test
    void suggestVehicle_withoutNetwork_keepsManhattanOrder() {
        Incident incident = accident();

        assertEquals("AMB-FAR", dispatch.suggestVehicle(incident.getId()).getId());
    }

    @Test
    void suggestVehicle_withNetwork_picksSmallestPrecomputedDistance() {
        dispatch.setRoadNetwork(network);
        Incident incident = accident();

        assertEquals("AMB-NEAR", dispatch.suggestVehicle(incident.getId()).getId());
        assertNotNull(dispatch.getResponseMatrix());
    }

    @Test
    void suggestVehicle_noVehicleCanReachTheIncident_returnsNull() {
        dispatch.setRoadNetwork(network);
        network.blockRoad(new Position(2, 3), new Position(2, 4)); // (2,2)-(2,3) become an island
        Incident incident = accident();

        assertNull(dispatch.suggestVehicle(incident.getId()));
    }

    @Test
    void attendNext_withNetwork_sendsTheClosestVehicleByGraph() {
        dispatch.setRoadNetwork(network);
        Incident incident = accident();

        dispatch.attendNext();

        assertEquals("AMB-NEAR", incident.getAssignedVehicleId());
    }

    // ------------------------------------------------------------ RF32: Dijkstra route on assignment

    @Test
    void assignVehicle_withNetwork_setsLeastCostRouteFromVehicleToIncident() {
        dispatch.setRoadNetwork(network);
        Incident incident = accident();

        dispatch.assignVehicle("AMB-NEAR", incident.getId(), true);

        LinkedList<Position> route = vehicles.findVehicleById("AMB-NEAR").getPlannedRoute();
        assertNotNull(route);
        assertEquals(5, route.size());
        assertEquals(new Position(0, 4), route.getFirst());
        assertEquals(INCIDENT, route.getLast());
        DispatchRecord record = dispatch.getDispatchRecord(incident.getId());
        assertEquals(4.0, record.getRouteCost(), DELTA);
        assertEquals("AMB-NEAR", record.getVehicleId());
    }

    @Test
    void assignVehicle_congestedRoad_routeCostUsesCongestedWeights() {
        dispatch.setRoadNetwork(network);
        network.setCongestionFactor(new Position(2, 4), new Position(2, 3), 3.0);
        Incident incident = accident();

        dispatch.assignVehicle("AMB-NEAR", incident.getId(), true);

        // 1 + 1 + 3 + 1: the only way in is the congested road
        assertEquals(6.0, dispatch.getDispatchRecord(incident.getId()).getRouteCost(), DELTA);
    }

    @Test
    void assignVehicle_bestVehicle_recordIsOptimal() {
        dispatch.setRoadNetwork(network);
        Incident incident = accident();

        dispatch.assignVehicle("AMB-NEAR", incident.getId(), true);

        DispatchRecord record = dispatch.getDispatchRecord(incident.getId());
        assertEquals(4.0, record.getOptimalCost(), DELTA);
        assertTrue(record.isOptimal());
        assertFalse(record.isWasteful());
    }

    @Test
    void assignVehicle_farVehicle_recordIsWastefulAgainstFloydOptimum() {
        dispatch.setRoadNetwork(network);
        Incident incident = accident();

        dispatch.assignVehicle("AMB-FAR", incident.getId(), true);

        DispatchRecord record = dispatch.getDispatchRecord(incident.getId());
        assertEquals(10.0, record.getRouteCost(), DELTA);
        assertEquals(4.0, record.getOptimalCost(), DELTA);
        assertFalse(record.isOptimal());
        assertTrue(record.isWasteful());
    }

    @Test
    void assignVehicle_estimatedAttentionTimeIsWaitPlusTravel() {
        dispatch.setRoadNetwork(network);
        Incident incident = accident(); // generated at second 0
        clock.advance(3);

        dispatch.assignVehicle("AMB-NEAR", incident.getId(), true);

        DispatchRecord record = dispatch.getDispatchRecord(incident.getId());
        assertEquals(3, record.getAssignedAt());
        assertEquals(4.0, record.getEstimatedTravelTime(), DELTA);       // cost / VEHICLE_SPEED
        assertEquals(7.0, record.getEstimatedAttentionTime(), DELTA);    // 3 s waiting + 4 s travelling
    }

    @Test
    void assignVehicle_unreachableIncident_isRejectedAndNothingChanges() {
        dispatch.setRoadNetwork(network);
        network.blockRoad(new Position(2, 3), new Position(2, 4));
        Incident incident = accident();

        assertThrows(InvalidAssignmentException.class,
                () -> dispatch.assignVehicle("AMB-NEAR", incident.getId(), true));
        assertEquals(VehicleStatus.AVAILABLE, vehicles.findVehicleById("AMB-NEAR").getStatus());
        assertNull(incident.getAssignedVehicleId());
        assertNull(dispatch.getDispatchRecord(incident.getId()));
    }

    @Test
    void assignVehicle_notConfirmed_doesNotPlanAnyRoute() {
        dispatch.setRoadNetwork(network);
        Incident incident = accident();

        assertFalse(dispatch.assignVehicle("AMB-NEAR", incident.getId(), false));
        assertNull(vehicles.findVehicleById("AMB-NEAR").getPlannedRoute());
        assertNull(dispatch.getDispatchRecord(incident.getId()));
    }

    @Test
    void assignVehicle_withoutNetwork_worksAsBeforeWithoutRecord() {
        Incident incident = accident();

        assertTrue(dispatch.assignVehicle("AMB-NEAR", incident.getId(), true));
        assertNull(dispatch.getDispatchRecord(incident.getId()));
    }
}
