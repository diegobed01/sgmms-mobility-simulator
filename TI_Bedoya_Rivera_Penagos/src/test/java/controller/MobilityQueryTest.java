package controller;

import exceptions.InvalidMobilityQueryException;
import exceptions.SGMMSException;
import model.Position;
import model.SimulationSystem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** RF-11 - Mobility query of the traffic map: distance, estimated time and least-cost route. */
class MobilityQueryTest {

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    @Test
    void parse_acceptsCommaSpacesAndParentheses() {
        // Assert
        assertEquals(new Position(3, 4), MobilityQuery.parse("3,4", "origen"));
        assertEquals(new Position(3, 4), MobilityQuery.parse(" (3, 4) ", "origen"));
        assertEquals(new Position(3, 4), MobilityQuery.parse("3 4", "origen"));
    }

    @Test
    void parse_emptyOrInvalid_explainsTheFormat() {
        // Act
        Exception empty = assertThrows(InvalidMobilityQueryException.class, () -> MobilityQuery.parse(" ", "origen"));
        Exception letters = assertThrows(InvalidMobilityQueryException.class, () -> MobilityQuery.parse("a,b", "destino"));

        // Assert
        assertTrue(empty.getMessage().contains("x,y"));
        assertTrue(letters.getMessage().contains("destino"));
    }

    @Test
    void describe_alongTheMainRoad_givesDistanceTimeAndRoute() {
        // Arrange
        SimulationSystem system = AppContext.load();

        // Act: (0,3) to (5,3) along the main road (one road of routes.json)
        String answer = MobilityQuery.describe(system, new Position(0, 3), new Position(5, 3));

        // Assert
        assertTrue(answer.contains("distancia 5.0"), answer);
        assertTrue(answer.contains("tiempo estimado de respuesta 5.0 s"), answer);
        assertTrue(answer.contains("(0,3) -> ") && answer.contains("(5,3)"), answer);
    }

    @Test
    void describe_toAnObstacle_isRejected() {
        // Arrange
        SimulationSystem system = AppContext.load();

        // Act + Assert: (1,1) is an obstacle in map.json
        assertThrows(SGMMSException.class, () -> MobilityQuery.describe(system, new Position(0, 0), new Position(1, 1)));
    }

    @Test
    void describe_withoutSimulation_asksToLoadIt() {
        // Act + Assert
        assertThrows(InvalidMobilityQueryException.class,
                () -> MobilityQuery.describe(null, new Position(0, 0), new Position(1, 0)));
    }
}
