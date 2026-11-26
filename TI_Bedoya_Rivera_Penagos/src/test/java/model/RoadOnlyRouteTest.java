package model;

import controller.AppContext;
import exceptions.InvalidMapException;
import model.structures.LinkedList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-6 / RF32 - The vehicles drive only on road cells (ROAD or MAIN_ROAD). The least-cost route never
 * goes over a house, a shop or an obstacle; a house or shop can only be the cell of the incident (the
 * last cell) or where a vehicle that attended it is parked (the first cell).
 */
class RoadOnlyRouteTest {

    private SimulationSystem system;
    private CityMap map;
    private RoadNetworkAnalyzer network;

    @BeforeEach
    void setUp() {
        AppContext.set(null);
        system = AppContext.load();
        map = system.getMap();
        network = system.getNetwork();
    }

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    /** Every cell a vehicle walks along the route, leg by leg (the legs of the routes file are long). */
    private LinkedList<Position> cellsWalked(LinkedList<Position> route) {
        LinkedList<Position> cells = new LinkedList<>();
        Position previous = null;
        for (Position waypoint : route) {
            if (previous == null) {
                cells.addLast(waypoint);
            } else {
                assertTrue(previous.getX() == waypoint.getX() || previous.getY() == waypoint.getY(),
                        "tramo en diagonal " + previous + " -> " + waypoint);
                Position cell = previous;
                while (!cell.equals(waypoint)) {
                    cell = new Position(cell.getX() + Integer.signum(waypoint.getX() - cell.getX()),
                            cell.getY() + Integer.signum(waypoint.getY() - cell.getY()));
                    cells.addLast(cell);
                }
            }
            previous = waypoint;
        }
        return cells;
    }

    @Test
    void everyRouteFromARoad_drivesOnlyOnRoads() {
        int checked = 0;
        for (int oy = 0; oy < map.getHeight(); oy++) {
            for (int ox = 0; ox < map.getWidth(); ox++) {
                Position origin = new Position(ox, oy);
                if (!network.isDrivable(origin)) {
                    continue;
                }
                for (int dy = 0; dy < map.getHeight(); dy++) {
                    for (int dx = 0; dx < map.getWidth(); dx++) {
                        Position destination = new Position(dx, dy);
                        if (!map.isWalkable(destination) || destination.equals(origin)) {
                            continue;
                        }
                        LeastCostRoute route = network.findLeastCostRoute(origin, destination);
                        assertTrue(route.isReachable(), origin + " -> " + destination);
                        LinkedList<Position> cells = cellsWalked(route.getRoute());
                        int index = 0;
                        for (Position cell : cells) {
                            boolean last = index == cells.size() - 1;
                            assertTrue(last || network.isDrivable(cell),
                                    origin + " -> " + destination + " pasa por " + cell + ": " + route.getRoute());
                            index++;
                        }
                        assertEquals(destination, cells.getLast());
                        checked++;
                    }
                }
            }
        }
        assertTrue(checked > 1000);
    }

    @Test
    void routeCost_isTheSameAsTheOptimumOfTheMatrix() {
        // the score compares the route of the vehicle with the Floyd-Warshall optimum: both use the same roads
        ResponseTimeMatrix matrix = system.getDispatchManager().getResponseMatrix();
        Position origin = new Position(0, 3);
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Position destination = new Position(x, y);
                if (map.isWalkable(destination)) {
                    assertEquals(matrix.getDistance(origin, destination),
                            network.findLeastCostRoute(origin, destination).getCost(), 1e-9, destination.toString());
                }
            }
        }
    }

    @Test
    void houseInTheMiddleOfTheBottomRoad_isGoneAround() {
        // (3,7) and (4,7) are houses: from (2,7) to (5,7) the vehicle goes up to row 6 and back
        LeastCostRoute route = network.findLeastCostRoute(new Position(2, 7), new Position(5, 7));

        assertEquals(5.0, route.getCost(), 1e-9);
        for (Position cell : cellsWalked(route.getRoute())) {
            assertTrue(network.isDrivable(cell), cell.toString());
        }
    }

    @Test
    void vehicleSentToAHouse_walksOnRoadsAndOnlyEntersTheHouseAtTheEnd() {
        // Arrange: fire in the shop (7,0); BOM-01 starts at (9,0)
        Incident fire = system.reportIncident(IncidentType.FIRE, new Position(7, 0), Severity.HIGH, "Incendio");
        system.assign("BOM-01", fire.getId());
        Vehicle truck = system.getVehicleManager().findVehicleById("BOM-01");

        // Act + Assert
        for (int s = 0; s < 30 && truck.getStatus() == VehicleStatus.EN_ROUTE; s++) {
            system.tick();
            Position now = truck.getPosition();
            assertTrue(network.isDrivable(now) || now.equals(fire.getLocation()), "el camión pasó por " + now);
        }
        assertEquals(fire.getLocation(), truck.getPosition());
        assertEquals(IncidentStatus.IN_PROGRESS, fire.getStatus());
    }

    @Test
    void routesFile_cannotCrossAHouse() {
        // a straight segment of the routes file over the houses (3,7) and (4,7)
        LinkedList<Route> routes = new LinkedList<>();
        routes.addLast(new Route(new Position(0, 7), new Position(9, 7), 9.0));

        assertThrows(InvalidMapException.class, () -> new RoadNetworkAnalyzer(map, new Position(0, 3), routes));
    }
}
