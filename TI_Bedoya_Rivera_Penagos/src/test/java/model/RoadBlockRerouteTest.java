package model;

import controller.RoadBlockActions;
import model.structures.LinkedList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CyED RF31 + RF32: a blocked road disappears from the planned route of the vehicles already en route
 * (Dijkstra again from where they are), and the map can draw the blocked roads.
 */
class RoadBlockRerouteTest {

    private static final String OPEN_CITY = "{\"center\": {\"x\":0,\"y\":0}, \"grid\": ["
            + "[0,0,0,0,0],[0,0,0,0,0],[0,0,0,0,0],[0,0,0,0,0],[0,0,0,0,0]]}";
    /** Z = (2,2) is only reachable through the road (2,3)-(2,4). */
    private static final String WALLED_CITY = "{\"center\": {\"x\":0,\"y\":0}, \"grid\": ["
            + "[0,0,0,0,0],[0,1,1,1,0],[0,1,0,1,0],[0,1,0,1,0],[0,0,0,0,0]]}";

    @TempDir
    Path dir;

    private SimulationSystem city(String map, int x, int y) throws IOException {
        return SimulationSystem.fromFiles(write("map.json", map), write("routes.json", "{\"routes\": []}"),
                write("vehicles.json", "{\"vehicles\": [{\"id\":\"AMB-1\",\"type\":\"AMBULANCE\",\"x\":" + x
                        + ",\"y\":" + y + "}]}"));
    }

    private String write(String name, String json) throws IOException {
        Path file = dir.resolve(name);
        Files.writeString(file, json, StandardCharsets.UTF_8);
        return file.toString();
    }

    private static boolean uses(LinkedList<Position> route, Position a, Position b) {
        Position previous = null;
        for (Position step : route) {
            if (previous != null && ((previous.equals(a) && step.equals(b)) || (previous.equals(b) && step.equals(a)))) {
                return true;
            }
            previous = step;
        }
        return false;
    }

    private static Position last(LinkedList<Position> route) {
        return route.get(route.size() - 1);
    }

    @Test
    void blockRoad_onTheRouteOfAVehicleEnRoute_replansItAroundTheBlock() throws IOException {
        SimulationSystem system = city(OPEN_CITY, 0, 0);
        Incident crash = system.reportIncident(IncidentType.ACCIDENT, new Position(4, 0), Severity.HIGH, "choque");
        system.assign("AMB-1", crash.getId());
        Vehicle ambulance = system.getVehicleManager().findVehicleById("AMB-1");
        assertTrue(uses(ambulance.getPlannedRoute(), new Position(1, 0), new Position(2, 0)));

        int rerouted = system.blockRoad(new Position(1, 0), new Position(2, 0));

        assertEquals(1, rerouted);
        assertFalse(uses(ambulance.getPlannedRoute(), new Position(1, 0), new Position(2, 0)));
        assertEquals(new Position(0, 0), ambulance.getPlannedRoute().getFirst());
        assertEquals(crash.getLocation(), last(ambulance.getPlannedRoute()));
    }

    @Test
    void blockRoad_outsideEveryRoute_doesNotTouchThePlannedRoutes() throws IOException {
        SimulationSystem system = city(OPEN_CITY, 0, 0);
        Incident crash = system.reportIncident(IncidentType.ACCIDENT, new Position(4, 0), Severity.HIGH, "choque");
        system.assign("AMB-1", crash.getId());
        LinkedList<Position> before = system.getVehicleManager().findVehicleById("AMB-1").getPlannedRoute();

        int rerouted = system.blockRoad(new Position(0, 4), new Position(1, 4));

        assertEquals(0, rerouted);
        assertSame(before, system.getVehicleManager().findVehicleById("AMB-1").getPlannedRoute());
    }

    @Test
    void blockedRoads_areListedForTheMapAndLeaveTheListWhenUnblocked() throws IOException {
        SimulationSystem system = city(OPEN_CITY, 0, 0);

        system.blockRoad(new Position(1, 1), new Position(1, 2));

        assertEquals(1, system.getNetwork().getBlockedRoads().size());
        assertEquals(new Road(new Position(1, 1), new Position(1, 2)), system.getNetwork().getBlockedRoads().getFirst());
        system.unblockRoad(new Position(1, 2), new Position(1, 1));
        assertTrue(system.getNetwork().getBlockedRoads().isEmpty());
    }

    @Test
    void blockRoad_leavingTheIncidentUnreachable_stopsTheVehicleUntilTheRoadOpensAgain() throws IOException {
        SimulationSystem system = city(WALLED_CITY, 0, 4);
        Incident crash = system.reportIncident(IncidentType.ACCIDENT, new Position(2, 2), Severity.HIGH, "choque");
        system.assign("AMB-1", crash.getId());
        Vehicle ambulance = system.getVehicleManager().findVehicleById("AMB-1");

        system.blockRoad(new Position(2, 3), new Position(2, 4));
        system.tick();

        assertEquals(new Position(0, 4), ambulance.getPosition()); // it waits instead of crossing the block
        system.unblockRoad(new Position(2, 3), new Position(2, 4));
        assertEquals(crash.getLocation(), last(ambulance.getPlannedRoute()));
        system.tick();
        assertEquals(new Position(1, 4), ambulance.getPosition());
    }

    @Test
    void blockFromTheMap_tellsHowManyVehiclesChangedTheirRoute() throws IOException {
        SimulationSystem system = city(OPEN_CITY, 0, 0);
        Incident crash = system.reportIncident(IncidentType.ACCIDENT, new Position(4, 0), Severity.HIGH, "choque");
        system.assign("AMB-1", crash.getId());

        String message = RoadBlockActions.block(system, new Position(2, 0), new Position(3, 0));

        assertTrue(message.contains("1 vehículo en camino cambió de ruta"), message);
    }
}
