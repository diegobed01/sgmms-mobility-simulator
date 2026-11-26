package model;

import controller.AppContext;
import exceptions.RouteNotFoundException;
import model.structures.LinkedList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-6 - The vehicle sent to an incident walks its route on the map one cell per simulation second,
 * instead of jumping a whole road (intersection to intersection) at once.
 */
class VehicleStepTest {

    private VehicleMover mover;
    private Vehicle patrol;
    private LinkedList<Position> route;

    @BeforeEach
    void setUp() {
        AppContext.set(null);
        CityMap map = AppContext.load().getMap();
        mover = new VehicleMover(new RouteManager(map));
        patrol = new Vehicle("PAT-T", VehicleType.PATROL, new Position(0, 3));
        route = new LinkedList<>();
        route.addLast(new Position(0, 3));
        route.addLast(new Position(5, 3));
        route.addLast(new Position(5, 0));
    }

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    @Test
    void stepOneCell_movesOnlyOneCellOfTheRoad() {
        // Act
        Position after = mover.stepOneCell(patrol, route);

        // Assert
        assertEquals(new Position(1, 3), after);
        assertEquals(new Position(1, 3), patrol.getPosition());
    }

    @Test
    void stepOneCell_turnsAtTheIntersection() {
        // Arrange
        patrol.setPosition(new Position(5, 3));

        // Act
        Position after = mover.stepOneCell(patrol, route);

        // Assert
        assertEquals(new Position(5, 2), after);
    }

    @Test
    void stepOneCell_atTheDestination_staysThere() {
        // Arrange
        patrol.setPosition(new Position(5, 0));

        // Act + Assert
        assertEquals(new Position(5, 0), mover.stepOneCell(patrol, route));
    }

    @Test
    void stepOneCell_outOfTheRoute_isRejected() {
        // Arrange
        patrol.setPosition(new Position(9, 7));

        // Act + Assert
        assertThrows(RouteNotFoundException.class, () -> mover.stepOneCell(patrol, route));
    }

    @Test
    void assignedVehicle_needsOneSecondPerCellToArrive() {
        // Arrange: PAT-01 starts at (0,3); the robbery at (5,0) is 5 + 3 = 8 cells away by road
        AppContext.set(null);
        SimulationSystem system = AppContext.load();
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(5, 0), Severity.HIGH, "Robo");
        system.assign("PAT-01", robbery.getId());
        Vehicle vehicle = system.getVehicleManager().findVehicleById("PAT-01");

        // Act
        system.tick();
        Position afterOneSecond = vehicle.getPosition();
        int seconds = 1;
        while (vehicle.getStatus() == VehicleStatus.EN_ROUTE && seconds < 30) {
            system.tick();
            seconds++;
        }

        // Assert
        assertEquals(new Position(1, 3), afterOneSecond);
        assertEquals(8, seconds);
        assertEquals(new Position(5, 0), vehicle.getPosition());
        assertEquals(IncidentStatus.IN_PROGRESS, robbery.getStatus());
    }
}
