package model;

import exceptions.EmptyStructureException;
import exceptions.InvalidMovementException;
import exceptions.InvalidPositionException;
import model.structures.Stack;

/**
 * The municipal operator who moves over the traffic map.
 * Every valid movement is pushed in a {@link Stack} (RF21) so it can be undone (U key / "Undo" button).
 */
public class Operator {

    private final CityMap map;
    private Position position;
    private int score;
    private final Stack<Movement> movementHistory = new Stack<>();
    private final OperatorHistory history; // may be null: then movements are not recorded (RF-17)

    /**
     * @throws InvalidPositionException if the map is null or the starting cell is not walkable
     */
    public Operator(CityMap map, Position start) throws InvalidPositionException {
        if (map == null) {
            throw new InvalidPositionException("El mapa del operador no puede ser nulo.");
        }
        if (!map.isWalkable(start)) {
            throw new InvalidPositionException("La posición inicial " + start + " no es transitable.");
        }
        this.map = map;
        this.position = start;
        this.history = null;
    }

    /**
     * Operator whose valid movements are also recorded in the history (RF-17).
     *
     * @throws InvalidPositionException if the map is null or the starting cell is not walkable
     */
    public Operator(CityMap map, Position start, OperatorHistory history) throws InvalidPositionException {
        if (map == null) {
            throw new InvalidPositionException("El mapa del operador no puede ser nulo.");
        }
        if (!map.isWalkable(start)) {
            throw new InvalidPositionException("La posición inicial " + start + " no es transitable.");
        }
        this.map = map;
        this.position = start;
        this.history = history;
    }

    /** @return the accumulated score of the operator (RF-14). */
    public int getScore() {
        return score;
    }

    /** Adds points to the score. Only the {@link ScoreCalculator} calls it. */
    void addScore(int points) {
        score += points;
    }

    public Position getPosition() {
        return position;
    }

    /**
     * Moves the operator one cell. If the destination is outside the map or is an obstacle
     * (restricted zone, N5) the position does not change.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @return the new position
     * @throws InvalidMovementException if the direction is null or the destination is not walkable
     */
    public Position move(Direction direction) throws InvalidMovementException {
        if (direction == null) {
            throw new InvalidMovementException("La dirección de movimiento no puede ser nula.");
        }
        Position target = position.translate(direction);
        if (!map.isInside(target)) {
            throw new InvalidMovementException("No puedes salir del mapa: la posición " + target + " está fuera de los límites.");
        }
        if (!map.isWalkable(target)) {
            throw new InvalidMovementException("No puedes atravesar la zona restringida en " + target + ".");
        }
        movementHistory.push(new Movement(position, target, direction));
        position = target;
        return position;
    }

    /**
     * Moves the operator like {@link #move(Direction)} and, if the move is valid, records it in the
     * history as a MOVEMENT action. An invalid move throws before anything is recorded.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @return the new position
     * @throws InvalidMovementException if the direction is null or the destination is not walkable
     */
    public Position moveOperator(Direction direction) throws InvalidMovementException {
        Position from = position;
        Position to = move(direction);
        if (history != null) {
            history.recordAction(new OperatorAction(ActionType.MOVEMENT,
                    "Movimiento " + direction + " de " + from + " a " + to));
        }
        return to;
    }

    /**
     * Undoes the last valid movement (U key / "Undo" button, RF21): pops it from the stack and
     * restores the previous position.
     * <p>Time: O(1) in every case (pop on the head of the list). Space: O(1).</p>
     *
     * @return the undone movement
     * @throws EmptyStructureException if there are no movements to undo; the view must catch it and
     *                                 show the message without closing the application
     */
    public Movement undo() throws EmptyStructureException {
        if (movementHistory.isEmpty()) {
            throw new EmptyStructureException("No hay movimientos para deshacer.");
        }
        Movement last = movementHistory.pop();
        position = last.getFrom();
        return last;
    }

    /** @return the last movement without removing it, or null if there is none. Time O(1). */
    public Movement getLastMovement() {
        return movementHistory.isEmpty() ? null : movementHistory.peek();
    }

    /** @return how many movements can be undone. Time O(1). */
    public int getMovementCount() {
        return movementHistory.size();
    }
}
