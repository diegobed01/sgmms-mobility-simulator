package controller;

import exceptions.EmptyStructureException;
import exceptions.InvalidMovementException;
import model.Direction;
import model.Operator;

/**
 * Translates the keys pressed on the traffic map into actions of the operator: W, A, S, D and the
 * arrows move it, U undoes the last movement. It does not use JavaFX (the controller passes the name of
 * the key), so it is tested with plain JUnit.
 * <p>
 * A movement that the model rejects (outside the map, restricted zone, nothing to undo) does not change
 * the position and leaves the explanation in {@link #getMessage()}; the application keeps running.
 * </p>
 */
public class OperatorKeyHandler {

    /** What happened with a key. */
    public enum Outcome {
        /** The operator moved. */
        MOVED,
        /** The last movement was undone. */
        UNDONE,
        /** The key was valid but the model rejected the action; see {@link #getMessage()}. */
        REJECTED,
        /** The key does not belong to the map (nothing was done). */
        IGNORED
    }

    private static final String UNDO_KEY = "U";

    private final Operator operator;
    private String message = "";

    /**
     * Creates a handler that moves the given operator. Time O(1), space O(1).
     *
     * @throws IllegalArgumentException if the operator is null
     */
    public OperatorKeyHandler(Operator operator) {
        if (operator == null) {
            throw new IllegalArgumentException("El operador no puede ser nulo.");
        }
        this.operator = operator;
    }

    /**
     * Applies the key. {@link #getMessage()} is cleared unless the action was rejected.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @param keyName name of the key as JavaFX gives it ("W", "UP", "U"...), in upper or lower case
     */
    public Outcome handle(String keyName) {
        message = "";
        if (keyName != null && UNDO_KEY.equalsIgnoreCase(keyName.trim())) {
            return undo();
        }
        Direction direction;
        try {
            direction = Direction.fromKey(keyName);
        } catch (InvalidMovementException notAMovementKey) {
            return Outcome.IGNORED;
        }
        try {
            operator.moveOperator(direction);
            return Outcome.MOVED;
        } catch (InvalidMovementException rejected) {
            message = rejected.getMessage();
            return Outcome.REJECTED;
        }
    }

    private Outcome undo() {
        try {
            operator.undo();
            return Outcome.UNDONE;
        } catch (EmptyStructureException nothingToUndo) {
            message = nothingToUndo.getMessage();
            return Outcome.REJECTED;
        }
    }

    /** @return the explanation of the last rejected action, or an empty text if the last key was not rejected. Time O(1). */
    public String getMessage() {
        return message;
    }
}
