package model;

import java.io.Serializable;

/**
 * A valid movement of the operator, stored in the movements stack (RF21) to allow undo.
 */
public class Movement implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Position from;
    private final Position to;
    private final Direction direction;

    public Movement(Position from, Position to, Direction direction) {
        this.from = from;
        this.to = to;
        this.direction = direction;
    }

    public Position getFrom() {
        return from;
    }

    public Position getTo() {
        return to;
    }

    public Direction getDirection() {
        return direction;
    }

    @Override
    public String toString() {
        return direction + ": " + from + " -> " + to;
    }
}
