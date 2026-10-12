package model;

import exceptions.EmptyStructureException;
import exceptions.InvalidMovementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** CyED RF21: movement history in a stack and undo. */
class OperatorTest {

    private Operator operator;

    /** Stage: 3x3 map with an obstacle in the center (1,1); operator at (0,0). */
    @BeforeEach
    void setUp() {
        CityMap map = new CityMap(new int[][]{
                {0, 0, 0},
                {0, 1, 0},
                {0, 0, 0}
        });
        operator = new Operator(map, new Position(0, 0));
    }

    @Test
    void validMoveIsPushed() {
        operator.move(Direction.RIGHT);
        assertEquals(new Position(1, 0), operator.getPosition());
        assertEquals(1, operator.getMovementCount());
        assertEquals(Direction.RIGHT, operator.getLastMovement().getDirection());
    }

    @Test
    void invalidMoveIsNotPushed() {
        assertThrows(InvalidMovementException.class, () -> operator.move(Direction.UP));
        operator.move(Direction.RIGHT); // (1,0)
        assertThrows(InvalidMovementException.class, () -> operator.move(Direction.DOWN)); // obstacle
        assertEquals(1, operator.getMovementCount());
    }

    @Test
    void undoRestoresPositionsInLifoOrder() {
        operator.move(Direction.RIGHT); // (1,0)
        operator.move(Direction.RIGHT); // (2,0)
        operator.move(Direction.DOWN);  // (2,1)
        assertEquals(Direction.DOWN, operator.undo().getDirection());
        assertEquals(new Position(2, 0), operator.getPosition());
        operator.undo();
        assertEquals(new Position(1, 0), operator.getPosition());
        assertEquals(1, operator.getMovementCount());
    }

    @Test
    void undoWithEmptyHistoryThrows() {
        assertThrows(EmptyStructureException.class, () -> operator.undo());
        assertEquals(new Position(0, 0), operator.getPosition());
        assertNull(operator.getLastMovement());
    }
}
