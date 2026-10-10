package model;

import exceptions.InvalidMovementException;

import java.util.Locale;

/** Movement directions of the operator and the vehicles. */
public enum Direction {
    UP(0, -1),
    LEFT(-1, 0),
    DOWN(0, 1),
    RIGHT(1, 0);

    private final int dx;
    private final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public int getDx() {
        return dx;
    }

    public int getDy() {
        return dy;
    }

    /**
     * Translates a keyboard key into a direction. Accepts W, A, S, D and the identifiers
     * UP, LEFT, DOWN, RIGHT of the arrow keys, in upper or lower case.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @throws InvalidMovementException if the key is null, empty or not a movement key
     */
    public static Direction fromKey(String key) throws InvalidMovementException {
        if (key == null || key.trim().isEmpty()) {
            throw new InvalidMovementException("La tecla está vacía: no corresponde a ningún movimiento.");
        }
        switch (key.trim().toUpperCase(Locale.ROOT)) {
            case "W":
            case "UP":
                return UP;
            case "A":
            case "LEFT":
                return LEFT;
            case "S":
            case "DOWN":
                return DOWN;
            case "D":
            case "RIGHT":
                return RIGHT;
            default:
                throw new InvalidMovementException("La tecla '" + key + "' no corresponde a ningún movimiento.");
        }
    }
}
