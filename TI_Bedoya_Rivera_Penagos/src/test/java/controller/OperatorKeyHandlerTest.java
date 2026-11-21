package controller;

import controller.OperatorKeyHandler.Outcome;
import model.CityMap;
import model.Operator;
import model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-2 - OperatorKeyHandler: keys of the traffic map (W, A, S, D, arrows and U).
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - The key arrives as the JavaFX name of the key ("W", "UP", "U"...).
 *  - Map of 3 rows x 3 columns {{0,0,0},{0,1,0},{0,0,0}}: the only obstacle is the centre (1,1);
 *    the operator starts at (0,0). Position(x, y): x = column, y = row.
 *  - Undo uses the movements stack of the Operator (RF-21).
 */
class OperatorKeyHandlerTest {

    private Operator operator;
    private OperatorKeyHandler handler;

    @BeforeEach
    void setUp() throws Exception {
        CityMap map = new CityMap(new int[][]{{0, 0, 0}, {0, 1, 0}, {0, 0, 0}});
        operator = new Operator(map, new Position(0, 0));
        handler = new OperatorKeyHandler(operator);
    }

    @Test
    void handle_wasdKeys_moveTheOperator() {
        assertEquals(Outcome.MOVED, handler.handle("D"));
        assertEquals(new Position(1, 0), operator.getPosition());
        assertEquals(Outcome.MOVED, handler.handle("D"));
        assertEquals(Outcome.MOVED, handler.handle("S"));
        assertEquals(new Position(2, 1), operator.getPosition());
        assertEquals(Outcome.REJECTED, handler.handle("A"), "el centro (1,1) es un obstáculo");
        assertEquals(new Position(2, 1), operator.getPosition());
        assertEquals(Outcome.MOVED, handler.handle("W"));
        assertEquals(new Position(2, 0), operator.getPosition());
    }

    @Test
    void handle_arrowKeys_produceTheSameMovementsAsWasd() {
        assertEquals(Outcome.MOVED, handler.handle("RIGHT"));
        assertEquals(new Position(1, 0), operator.getPosition());
        assertEquals(Outcome.MOVED, handler.handle("LEFT"));
        assertEquals(new Position(0, 0), operator.getPosition());
        assertEquals(Outcome.MOVED, handler.handle("DOWN"));
        assertEquals(new Position(0, 1), operator.getPosition());
        assertEquals(Outcome.MOVED, handler.handle("UP"));
        assertEquals(new Position(0, 0), operator.getPosition());
    }

    @Test
    void handle_lowerCaseKey_isAccepted() {
        assertEquals(Outcome.MOVED, handler.handle("d"));
        assertEquals(new Position(1, 0), operator.getPosition());
    }

    @Test
    void handle_moveOutsideTheMap_isRejectedWithAMessageAndTheOperatorStays() {
        Outcome outcome = handler.handle("W");

        assertEquals(Outcome.REJECTED, outcome);
        assertFalse(handler.getMessage().isEmpty());
        assertTrue(handler.getMessage().contains("fuera"));
        assertEquals(new Position(0, 0), operator.getPosition());
        assertEquals(0, operator.getMovementCount());
    }

    @Test
    void handle_moveOntoAnObstacle_isRejectedWithAMessageAndTheOperatorStays() {
        handler.handle("D"); // (1,0), above the obstacle

        Outcome outcome = handler.handle("S");

        assertEquals(Outcome.REJECTED, outcome);
        assertTrue(handler.getMessage().contains("restringida"));
        assertEquals(new Position(1, 0), operator.getPosition());
    }

    @Test
    void handle_successfulMovementAfterARejection_clearsTheMessage() {
        handler.handle("W");
        assertFalse(handler.getMessage().isEmpty());

        handler.handle("D");

        assertEquals("", handler.getMessage());
    }

    @Test
    void handle_otherKeys_areIgnored() {
        assertEquals(Outcome.IGNORED, handler.handle("SPACE"));
        assertEquals(Outcome.IGNORED, handler.handle("Q"));
        assertEquals(Outcome.IGNORED, handler.handle(""));
        assertEquals(Outcome.IGNORED, handler.handle(null));
        assertEquals(new Position(0, 0), operator.getPosition());
        assertEquals("", handler.getMessage());
    }

    @Test
    void handle_undoKey_restoresThePreviousPosition() {
        handler.handle("D");
        handler.handle("D");

        Outcome outcome = handler.handle("U");

        assertEquals(Outcome.UNDONE, outcome);
        assertEquals(new Position(1, 0), operator.getPosition());
    }

    @Test
    void handle_undoWithoutMovements_isRejectedWithAMessageAndDoesNotCloseTheApplication() {
        Outcome outcome = handler.handle("U");

        assertEquals(Outcome.REJECTED, outcome);
        assertTrue(handler.getMessage().contains("No hay movimientos"));
        assertEquals(new Position(0, 0), operator.getPosition());
    }

    @Test
    void constructor_nullOperator_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> new OperatorKeyHandler(null));
    }
}
