package model;

import exceptions.InvalidAssignmentException;
import exceptions.InvalidMapException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * System test: the whole model working together through {@link SimulationSystem}, from the JSON files to
 * the score and the indicators. Every structure and graph algorithm of the project takes part:
 * JSON load + BFS validation (RF-15, RF30), incident registration in hash table, BST, heap and dispatch
 * queue (RF23, RF26, RF27), vehicle suggestion with the Floyd-Warshall matrix (RF28, RF33), Dijkstra
 * route (RF32), vehicles moving along their route cycle by cycle, congestion (RF29), resolution and
 * score with the routing rule (RF-14, RF35), blocked roads and DFS components (RF31), Prim/Kruskal
 * corridors (RF34), indicators (RF-13, RF30, RF33a), events (RF24) and the operator's stack (RF21).
 * <p>Stage "walled city" (files written in a temporary folder), Monitoring Center C = (0,0):</p>
 * <pre>
 *        x=0 1 2 3 4
 *   y=0    C 0 F 0 P      F = AMB-FAR (2,0): graph distance 10 to Z
 *   y=1    0 1 1 1 0      P = PAT-1   (4,0)
 *   y=2    0 1 Z 1 0      N = AMB-NEAR (0,4): graph distance 4 to Z
 *   y=3    0 1 0 1 0      Z = (2,2), only reachable through (2,4)
 *   y=4    N 0 0 0 0
 * </pre>
 */
class SimulationSystemTest {

    private static final double DELTA = 1e-9;
    private static final Position Z = new Position(2, 2);

    @TempDir
    Path dir;

    private SimulationSystem sim;

    private String write(String name, String json) throws IOException {
        Path file = dir.resolve(name);
        Files.writeString(file, json, StandardCharsets.UTF_8);
        return file.toString();
    }

    @BeforeEach
    void setUp() throws IOException {
        sim = SimulationSystem.fromFiles(
                write("map.json", "{\"center\": {\"x\":0,\"y\":0}, \"grid\": ["
                        + "[0,0,0,0,0],[0,1,1,1,0],[0,1,0,1,0],[0,1,0,1,0],[0,0,0,0,0]]}"),
                write("routes.json", "{\"routes\": []}"),
                write("vehicles.json", "{\"vehicles\": ["
                        + "{\"id\":\"AMB-FAR\",\"type\":\"AMBULANCE\",\"x\":2,\"y\":0},"
                        + "{\"id\":\"AMB-NEAR\",\"type\":\"AMBULANCE\",\"x\":0,\"y\":4},"
                        + "{\"id\":\"PAT-1\",\"type\":\"PATROL\",\"x\":4,\"y\":0}]}"));
    }

    private Vehicle vehicle(String id) {
        return sim.getVehicleManager().findVehicleById(id);
    }

    /** Runs cycles until the incident is being attended (at most limit cycles). */
    private int tickUntilAttended(Incident incident, int limit) {
        int cycles = 0;
        while (incident.getStatus() != IncidentStatus.IN_PROGRESS && cycles < limit) {
            sim.tick();
            cycles++;
        }
        return cycles;
    }

    // ------------------------------------------------------------ complete cycle

    @Test
    void fullCycle_accidentDispatchedByGraphRoutedResolvedAndScored() {
        Incident accident = sim.reportIncident(IncidentType.ACCIDENT, Z, Severity.HIGH, "choque");

        // suggestion by Floyd-Warshall distance, route by Dijkstra
        assertSame(accident, sim.dispatchNext());
        assertEquals("AMB-NEAR", accident.getAssignedVehicleId());
        DispatchRecord record = sim.getDispatchManager().getDispatchRecord(accident.getId());
        assertEquals(4.0, record.getRouteCost(), DELTA);
        assertTrue(record.isOptimal());
        assertEquals(VehicleStatus.EN_ROUTE, vehicle("AMB-NEAR").getStatus());

        // the vehicle follows its route one segment per cycle and starts the attention on arrival
        assertEquals(4, tickUntilAttended(accident, 50));
        assertEquals(Z, vehicle("AMB-NEAR").getPosition());
        assertEquals(VehicleStatus.ATTENDING, vehicle("AMB-NEAR").getStatus());

        sim.tick();
        ScoreResult score = sim.resolve(accident.getId());

        // HIGH 100 + time bonus 20 (5 s) + routing bonus 10
        assertEquals(130, score.getPoints());
        assertTrue(score.isRoutingBonusApplied());
        assertSame(score, sim.getLastScore());
        assertEquals(130, sim.getOperator().getScore());
        assertEquals(VehicleStatus.AVAILABLE, vehicle("AMB-NEAR").getStatus());
        assertTrue(sim.getIncidentManager().isConsistent());

        Indicators indicators = sim.refreshIndicators();
        assertEquals(0, indicators.getTotalIncidents());
        assertEquals(3, indicators.getAvailableVehicles());
        assertEquals(130, indicators.getScore());
        assertEquals(100.0, indicators.getCoveragePercentage(), DELTA);
        assertFalse(sim.getEvents().isEmpty());
    }

    @Test
    void tick_vehicleIsStillOnTheWayBeforeTheEndOfTheRoute() {
        Incident accident = sim.reportIncident(IncidentType.ACCIDENT, Z, Severity.HIGH, "choque");
        sim.dispatchNext();

        sim.tick();
        sim.tick();
        sim.tick();

        assertEquals(IncidentStatus.PENDING, accident.getStatus());
        assertEquals(VehicleStatus.EN_ROUTE, vehicle("AMB-NEAR").getStatus());
        assertEquals(new Position(2, 3), vehicle("AMB-NEAR").getPosition());
        assertEquals(3, sim.getClock().getSeconds());
    }

    @Test
    void wastefulManualDispatch_appliesResourcePenalty() {
        Incident accident = sim.reportIncident(IncidentType.ACCIDENT, Z, Severity.HIGH, "choque");

        assertTrue(sim.assign("AMB-FAR", accident.getId()));
        // AMB-NEAR leaves to another call, so AMB-FAR does not crash into it at (0,4) on its way
        Incident other = sim.reportIncident(IncidentType.ACCIDENT, new Position(4, 4), Severity.LOW, "otro");
        assertTrue(sim.assign("AMB-NEAR", other.getId()));
        assertEquals(10, tickUntilAttended(accident, 50));
        ScoreResult score = sim.resolve(accident.getId());

        // 100 + 20 (10 s) - 15: the optimum was 4, the route cost 10
        assertEquals(105, score.getPoints());
        assertTrue(score.isResourcePenaltyApplied());
    }

    @Test
    void tick_updatesTheCongestionOfTheRoadsAroundTheVehicles() {
        sim.tick();

        // zone (0,0) of 3x3 cells holds AMB-FAR: factor 1 + 0.5 x 1
        assertEquals(1.5, sim.getNetwork().findRoad(new Position(0, 0), new Position(1, 0)).getWeight(), DELTA);
    }

    // ------------------------------------------------------------ blocked roads

    @Test
    void blockedRoad_isolatedIncidentIsReportedAndCannotBeDispatchedUntilUnblocked() {
        sim.blockRoad(new Position(2, 3), new Position(2, 4));
        Incident accident = sim.reportIncident(IncidentType.ACCIDENT, Z, Severity.HIGH, "choque");

        assertTrue(sim.getIsolatedIncidents().contains(accident));
        assertThrows(InvalidAssignmentException.class, () -> sim.dispatchNext());
        assertTrue(sim.refreshIndicators().getCoveragePercentage() < 100.0);
        assertEquals(1, sim.getIndicators().getUnreachableIncidents());

        sim.unblockRoad(new Position(2, 3), new Position(2, 4));

        assertTrue(sim.getIsolatedIncidents().isEmpty());
        assertSame(accident, sim.dispatchNext());
    }

    // ------------------------------------------------------------ corridors and operator

    @Test
    void corridors_primAndKruskalAgreeAndFollowBlockedRoads() {
        EmergencyCorridorService corridors = sim.getCorridorService();

        assertEquals(17.0, corridors.getPrimCost(), DELTA);      // 18 zones, unit base distances
        assertEquals(17.0, corridors.getKruskalCost(), DELTA);

        sim.blockRoad(new Position(0, 1), new Position(0, 2)); // the ring still keeps everything connected
        assertEquals(corridors.getPrimCost(), corridors.getKruskalCost(), DELTA);
        assertFalse(corridors.getEmergencyCorridors().contains(sim.getNetwork().findRoad(new Position(0, 1), new Position(0, 2))));
    }

    @Test
    void operator_movesFromTheMonitoringCenterAndUndoes() {
        assertEquals(new Position(0, 0), sim.getOperator().getPosition());

        sim.getOperator().move(Direction.RIGHT);
        sim.getOperator().undo();

        assertEquals(new Position(0, 0), sim.getOperator().getPosition());
    }

    // ------------------------------------------------------------ configuration

    @Test
    void fromFiles_disconnectedCity_isRejected() throws IOException {
        String map = write("split.json", "{\"grid\": [[0,1,0],[0,1,0]]}");
        String routes = write("routes.json", "{\"routes\": []}");
        String vehicles = write("vehicles.json", "{\"vehicles\": []}");

        assertThrows(InvalidMapException.class, () -> SimulationSystem.fromFiles(map, routes, vehicles));
    }

    /** Path of a JSON file bundled with the application (src/main/resources/json). */
    private static String resource(String name) throws Exception {
        java.net.URL url = SimulationSystemTest.class.getResource("/json/" + name);
        assertNotNull(url, "missing resource /json/" + name);
        return new java.io.File(url.toURI()).getAbsolutePath();
    }

    @Test
    void bundledFiles_loadAndAttendAFireEndToEnd() throws Exception {
        SimulationSystem sample = SimulationSystem.fromFiles(resource("map.json"), resource("routes.json"),
                resource("vehicles.json"));

        assertTrue(sample.getNetwork().isConnected());
        assertEquals(sample.getCorridorService().getPrimCost(), sample.getCorridorService().getKruskalCost(), DELTA);

        // fire at (4,4): BOM-02 (4,6) is 2 segments away, BOM-01 (9,0) much farther
        Incident fire = sample.reportIncident(IncidentType.FIRE, new Position(4, 4), Severity.MEDIUM, "incendio");
        assertSame(fire, sample.dispatchNext());
        assertEquals("BOM-02", fire.getAssignedVehicleId());
        int cycles = 0;
        while (fire.getStatus() != IncidentStatus.IN_PROGRESS && cycles < 100) {
            sample.tick();
            cycles++;
        }
        ScoreResult score = sample.resolve(fire.getId());

        // MEDIUM 70 + time bonus 20 + routing bonus 10
        assertEquals(100, score.getPoints());
        assertEquals(score.getPoints(), sample.getOperator().getScore());
        assertTrue(sample.getIncidentManager().isConsistent());
    }
}
