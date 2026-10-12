package model;

import exceptions.EmptyStructureException;
import exceptions.InvalidActionException;
import exceptions.InvalidMovementException;
import model.structures.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-17 - Manage the simulation history.
 * Methods under test:
 *  - OperatorHistory.recordAction(OperatorAction)
 *  - Operator.moveOperator(Direction) - integration with OperatorHistory
 *  - OperatorHistory.getLastAction() / getFullHistory()
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new OperatorHistory() starts empty; getSize() returns the number of recorded actions.
 *  - new OperatorAction(ActionType type, String description) with getType(), getDescription() and
 *    getDateTime() (the date and time is set automatically when the action is recorded).
 *    The constructor does NOT validate: recordAction() is the one that rejects invalid actions.
 *  - recordAction(...) returns the recorded OperatorAction.
 *  - getFullHistory() returns the project's own LinkedList<OperatorAction> (no java.util), oldest first.
 *  - new Operator(CityMap map, Position start, OperatorHistory history); moveOperator(Direction) returns the new Position.
 *  - InvalidActionException and InvalidMovementException are unchecked (extend RuntimeException).
 */
class OperatorHistoryTest {

    private OperatorHistory history;

    @BeforeEach
    void setUp() {
        history = new OperatorHistory();
    }

    // ---------- Helpers ----------

    private OperatorAction action(ActionType type, String description) {
        return new OperatorAction(type, description);
    }

    /** Records ASSIGN_VEHICLE, START_ATTENTION and RESOLVE_INCIDENT, in that order. */
    private void recordThreeActions() {
        history.recordAction(action(ActionType.ASSIGN_VEHICLE, "Assigned VEH-1 to INC-1"));
        history.recordAction(action(ActionType.START_ATTENTION, "Started attention of INC-1"));
        history.recordAction(action(ActionType.RESOLVE_INCIDENT, "Resolved INC-1"));
    }

    // ---------- recordAction(OperatorAction) ----------

    @Test
    void recordAction_validAction_isRecordedWithTypeDescriptionAndDateTime() {
        // Arrange
        OperatorAction action = action(ActionType.ASSIGN_VEHICLE, "Asignó VEH-1 a INC-1");

        // Act
        OperatorAction recorded = history.recordAction(action);

        // Assert
        assertEquals(ActionType.ASSIGN_VEHICLE, recorded.getType());
        assertEquals("Asignó VEH-1 a INC-1", recorded.getDescription());
        assertNotNull(recorded.getDateTime());
        assertEquals(1, history.getSize());
    }

    @Test
    void recordAction_nullAction_throwsAndHistoryStaysEmpty() {
        // Act + Assert
        assertThrows(InvalidActionException.class, () -> history.recordAction(null));
        assertEquals(0, history.getSize());
    }

    @Test
    void recordAction_emptyDescription_throwsAndHistoryStaysEmpty() {
        // Arrange
        OperatorAction action = action(ActionType.MOVEMENT, "");

        // Act + Assert
        assertThrows(InvalidActionException.class, () -> history.recordAction(action));
        assertEquals(0, history.getSize());
    }

    @Test
    void recordAction_nullType_throwsAndHistoryStaysEmpty() {
        // Arrange
        OperatorAction action = action(null, "Acción sin tipo");

        // Act + Assert
        assertThrows(InvalidActionException.class, () -> history.recordAction(action));
        assertEquals(0, history.getSize());
    }

    // ---------- Operator.moveOperator(Direction) - integration with OperatorHistory ----------

    @Test
    void moveOperator_validMove_isRecordedAsMovement() {
        // Arrange: 5x5 map without obstacles, operator at (2,2) connected to the history
        CityMap map = new CityMap(new int[][]{
                {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}});
        Operator operator = new Operator(map, new Position(2, 2), history);

        // Act
        operator.moveOperator(Direction.UP);

        // Assert
        assertEquals(ActionType.MOVEMENT, history.getLastAction().getType());
        assertEquals(1, history.getSize());
    }

    @Test
    void moveOperator_invalidMove_isNotRecorded() {
        // Arrange: operator at (0,0); moving LEFT leaves the map
        CityMap map = new CityMap(new int[][]{
                {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}});
        Operator operator = new Operator(map, new Position(0, 0), history);

        // Act + Assert
        assertThrows(InvalidMovementException.class, () -> operator.moveOperator(Direction.LEFT));
        assertEquals(0, history.getSize());
    }

    // ---------- getLastAction() / getFullHistory() ----------

    @Test
    void getLastAction_threeActions_returnsTheMostRecent() {
        // Arrange
        recordThreeActions();

        // Act
        OperatorAction last = history.getLastAction();

        // Assert
        assertEquals(ActionType.RESOLVE_INCIDENT, last.getType());
    }

    @Test
    void getLastAction_calledTwice_doesNotRemoveTheAction() {
        // Arrange
        history.recordAction(action(ActionType.ASSIGN_VEHICLE, "Assigned VEH-1 to INC-1"));

        // Act
        OperatorAction first = history.getLastAction();
        OperatorAction second = history.getLastAction();

        // Assert
        assertSame(first, second);
        assertEquals(1, history.getSize());
    }

    @Test
    void getFullHistory_threeActions_respectsChronologicalOrder() {
        // Arrange
        recordThreeActions();

        // Act
        LinkedList<OperatorAction> all = history.getFullHistory();

        // Assert
        assertEquals(3, all.size());
        assertEquals(ActionType.ASSIGN_VEHICLE, all.get(0).getType());
        assertEquals(ActionType.START_ATTENTION, all.get(1).getType());
        assertEquals(ActionType.RESOLVE_INCIDENT, all.get(2).getType());
    }

    @Test
    void getLastAction_emptyHistory_throwsEmptyStructureExceptionWithClearMessage() {
        // Act
        EmptyStructureException ex = assertThrows(EmptyStructureException.class, () -> history.getLastAction());

        // Assert: the message states that the history is empty
        String message = ex.getMessage().toLowerCase();
        assertTrue(message.contains("empty") || message.contains("vac"));
    }
}
