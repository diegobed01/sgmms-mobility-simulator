package model;

import exceptions.EmptyStructureException;
import exceptions.InvalidActionException;
import model.structures.LinkedList;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Chronological history of the operator's actions (RF-17). The actions are kept in the custom
 * {@link LinkedList}, oldest first, so the last one is the tail of the list.
 */
public class OperatorHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    private final LinkedList<OperatorAction> actions = new LinkedList<>();

    public OperatorHistory() {
        // starts empty
    }

    /**
     * Validates and records an action, stamping its date and time.
     * <p>Time: O(1) in every case (addLast uses the tail reference). Space: O(1).</p>
     *
     * @return the recorded action
     * @throws InvalidActionException if the action is null, has no type or has an empty description;
     *                                in that case nothing is recorded
     */
    public synchronized OperatorAction recordAction(OperatorAction action) {
        if (action == null) {
            throw new InvalidActionException("La acción a registrar no puede ser nula.");
        }
        if (action.getType() == null) {
            throw new InvalidActionException("La acción debe tener un tipo.");
        }
        String description = action.getDescription();
        if (description == null || description.isBlank()) {
            throw new InvalidActionException("La acción debe tener una descripción.");
        }
        action.markRecorded(LocalDateTime.now());
        actions.addLast(action);
        return action;
    }

    /**
     * Returns the most recent action without removing it.
     * <p>Time: O(1) (getLast uses the tail reference). Space: O(1).</p>
     *
     * @throws EmptyStructureException if the history is empty
     */
    public synchronized OperatorAction getLastAction() {
        if (actions.isEmpty()) {
            throw new EmptyStructureException("El historial de acciones está vacío.");
        }
        return actions.getLast();
    }

    /**
     * Returns a copy of the history, oldest first, so callers cannot change the history itself.
     * <p>Time: O(n). Space: O(n) for the copy.</p>
     */
    public synchronized LinkedList<OperatorAction> getFullHistory() {
        LinkedList<OperatorAction> copy = new LinkedList<>();
        for (OperatorAction a : actions) {
            copy.addLast(a);
        }
        return copy;
    }

    /** @return number of recorded actions. Time O(1). */
    public synchronized int getSize() {
        return actions.size();
    }
}
