package model;
import java.io.Serializable;

import java.io.Serializable;
import java.util.Objects;

/**
 * Immutable coordinate on the map. x is the column and y is the row.
 */
public final class Position implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int x;
    private final int y;

    public Position(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    /** @return the neighbouring position in the given direction (it may be outside the map). */
    public Position translate(Direction direction) {
        return new Position(x + direction.getDx(), y + direction.getDy());
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Position)) {
            return false;
        }
        Position that = (Position) other;
        return x == that.x && y == that.y;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}