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
    public Operator(CityMap map, Position position, OperatorHistory history) {
        this.map = map;
        this.position = position;
        this.history = history;
    }


    private final CityMap map;
    private Position position;
    private final Stack<Movement> movementHistory = new Stack<>();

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
    }

    public Position getPosition() {
        return position;
    }
    }
}