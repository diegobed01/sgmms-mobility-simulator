package model;

import exceptions.InvalidMobilityQueryException;
import exceptions.RouteNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-11 - Query mobility information.
 * Method under test: MobilityService.estimateResponse(Position origin, Position destination, double speed).
 *
 * Convention: Position(x, y) where x = column and y = row. Matrices are written row by row.
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new CityMap(int[][] grid)      : map where every road has weight 1.0 (0 = road, 1 = obstacle).
 *  - new MobilityService(CityMap map)
 *  - estimateResponse(...) returns a MobilityResponse with getDistance() and getEstimatedTime().
 */
class MobilityServiceTest {

    private static final double DELTA = 1e-9;

    private MobilityService service;

    // ---------- Scenarios ----------

    /** Map A, 3 rows x 3 columns: obstacles at (0,1) and (1,1); the only crossing between the top and bottom rows is column x = 2. */
    private void setupStageA() {
        int[][] grid = {
                {0, 0, 0},
                {1, 1, 0},
                {0, 0, 0}
        };
        service = new MobilityService(new CityMap(grid));
    }

    /** Map B, 3 rows x 3 columns: column x = 1 is completely blocked. */
    private void setupStageB() {
        int[][] grid = {
                {0, 1, 0},
                {0, 1, 0},
                {0, 1, 0}
        };
        service = new MobilityService(new CityMap(grid));
    }

    @BeforeEach
    void setUp() {
        setupStageA(); // default scenario; case 5 uses map B
    }

    // ---------- Test cases ----------

    @Test
    void estimateResponse_connectedPoints_returnsDistanceAndTime() {
        // Arrange: map A, speed = 2.0 segments/s
        setupStageA();

        // Act
        MobilityResponse response = service.estimateResponse(new Position(0, 0), new Position(0, 2), 2.0);

        // Assert
        assertEquals(6.0, response.getDistance(), DELTA);
        assertEquals(3.0, response.getEstimatedTime(), DELTA);
    }

    @Test
    void estimateResponse_samePoints_returnsZeroDistanceAndTime() {
        // Arrange
        setupStageA();

        // Act
        MobilityResponse response = service.estimateResponse(new Position(2, 2), new Position(2, 2), 1.0);

        // Assert
        assertEquals(0.0, response.getDistance(), DELTA);
        assertEquals(0.0, response.getEstimatedTime(), DELTA);
    }

    @Test
    void estimateResponse_nonPositiveSpeed_throwsInvalidMobilityQueryException() {
        // Arrange
        setupStageA();
        Position origin = new Position(0, 0);
        Position destination = new Position(0, 2);

        // Act + Assert
        assertThrows(InvalidMobilityQueryException.class,
                () -> service.estimateResponse(origin, destination, 0));
        assertThrows(InvalidMobilityQueryException.class,
                () -> service.estimateResponse(origin, destination, -1));
    }

    @Test
    void estimateResponse_pointOutsideMap_throwsInvalidMobilityQueryException() {
        // Arrange
        setupStageA();

        // Act + Assert (assertThrows also guarantees that no value is returned)
        assertThrows(InvalidMobilityQueryException.class,
                () -> service.estimateResponse(new Position(0, 0), new Position(8, 8), 1.0));
    }

    @Test
    void estimateResponse_noRoute_throwsRouteNotFoundException() {
        // Arrange
        setupStageB();

        // Act + Assert
        assertThrows(RouteNotFoundException.class,
                () -> service.estimateResponse(new Position(0, 0), new Position(2, 2), 1.0));
    }
}
