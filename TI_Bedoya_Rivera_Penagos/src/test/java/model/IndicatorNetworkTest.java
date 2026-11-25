package model;

import exceptions.InvalidIndicatorDataException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import model.structures.LinkedList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Graph indicators of the Monitoring Center: "coverage of the Monitoring Center" (CyED RF30, BFS) and
 * "estimated response time per zone" (CyED RF33a, Floyd-Warshall matrix, O(1) per zone).
 * <p>Stage "walled map" (as in {@link DispatchRoutingTest}), center C = (0,0), 18 walkable zones:</p>
 * <pre>
 *        x=0 1 2 3 4
 *   y=0    C 0 0 0 0
 *   y=1    0 1 1 1 0
 *   y=2    0 1 Z 1 0      Z = (2,2): response time 8
 *   y=3    0 1 0 1 0
 *   y=4    0 0 0 0 0
 * </pre>
 */
class IndicatorNetworkTest {

    private static final double DELTA = 1e-9;

    private IndicatorService service;
    private RoadNetworkAnalyzer network;
    private ResponseTimeMatrix matrix;
    private LinkedList<Vehicle> vehicles;

    @BeforeEach
    void setUp() {
        CityMap map = new CityMap(new int[][]{
                {0, 0, 0, 0, 0},
                {0, 1, 1, 1, 0},
                {0, 1, 0, 1, 0},
                {0, 1, 0, 1, 0},
                {0, 0, 0, 0, 0}
        });
        network = new RoadNetworkAnalyzer(map, new Position(0, 0));
        matrix = new ResponseTimeMatrix(network);
        service = new IndicatorService();
        vehicles = new LinkedList<>();
        vehicles.addLast(new Vehicle("AMB-1", VehicleType.AMBULANCE, new Position(0, 4)));
    }

    private static Incident incident(String id, int x, int y) {
        return new Incident(id, IncidentType.ACCIDENT, new Position(x, y), Severity.HIGH, "prueba", 0,
                java.time.LocalDateTime.now());
    }

    private LinkedList<Incident> incidents(Incident... list) {
        LinkedList<Incident> result = new LinkedList<>();
        for (Incident i : list) {
            result.addLast(i);
        }
        return result;
    }

    @Test
    void refresh_connectedNetwork_fullCoverageAndAverageResponseTime() {
        // Z = 8, (4,0) = 4: average 6
        service.refresh(incidents(incident("I1", 2, 2), incident("I2", 4, 0)), vehicles, 50, network, matrix);

        Indicators i = service.getIndicators();
        assertEquals(100.0, i.getCoveragePercentage(), DELTA);
        assertEquals(6.0, i.getAverageResponseTime(), DELTA);
        assertEquals(0, i.getUnreachableIncidents());
        assertEquals(2, i.getTotalIncidents());   // the APO indicators are still computed
        assertEquals(50, i.getScore());
    }

    @Test
    void getZoneResponseTime_afterRefresh_readsTheMatrix() {
        service.refresh(incidents(), vehicles, 0, network, matrix);

        assertEquals(8.0, service.getZoneResponseTime(new Position(2, 2)), DELTA);
        assertEquals(0.0, service.getZoneResponseTime(new Position(0, 0)), DELTA);
    }

    @Test
    void refresh_blockedRoadIsolatesAZone_lowersCoverageAndCountsUnreachableIncident() {
        network.blockRoad(new Position(2, 3), new Position(2, 4)); // (2,2) and (2,3) cut off

        service.refresh(incidents(incident("I1", 2, 2), incident("I2", 4, 0)), vehicles, 0, network, matrix);

        Indicators i = service.getIndicators();
        assertEquals(100.0 * 16 / 18, i.getCoveragePercentage(), DELTA);
        assertEquals(1, i.getUnreachableIncidents());
        assertEquals(4.0, i.getAverageResponseTime(), DELTA); // only the reachable one
    }

    @Test
    void refresh_noActiveIncidents_averageIsZero() {
        service.refresh(incidents(), vehicles, 0, network, matrix);

        assertEquals(0.0, service.getIndicators().getAverageResponseTime(), DELTA);
    }

    @Test
    void refresh_nullNetworkOrMatrix_throwsAndKeepsThePreviousValues() {
        service.refresh(incidents(incident("I1", 2, 2)), vehicles, 10, network, matrix);

        assertThrows(InvalidIndicatorDataException.class,
                () -> service.refresh(incidents(), vehicles, 0, null, matrix));
        assertThrows(InvalidIndicatorDataException.class,
                () -> service.refresh(incidents(), vehicles, 0, network, null));
        assertEquals(8.0, service.getIndicators().getAverageResponseTime(), DELTA);
        assertEquals(10, service.getIndicators().getScore());
    }

    @Test
    void getZoneResponseTime_withoutNetworkData_throws() {
        assertThrows(InvalidIndicatorDataException.class, () -> service.getZoneResponseTime(new Position(0, 0)));
    }

    @Test
    void refresh_withoutNetwork_keepsTheGraphIndicatorsAtZero() {
        // the basic refresh of RF-13 still works and leaves the graph indicators empty
        service.refresh(incidents(incident("I1", 2, 2)), vehicles, 0);

        assertEquals(0.0, service.getIndicators().getCoveragePercentage(), DELTA);
        assertEquals(0.0, service.getIndicators().getAverageResponseTime(), DELTA);
    }
}
