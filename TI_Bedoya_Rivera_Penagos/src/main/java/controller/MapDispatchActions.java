package controller;

import exceptions.EmptyStructureException;
import exceptions.InvalidAssignmentException;
import exceptions.InvalidIncidentException;
import model.Incident;
import model.Position;
import model.ScoreResult;
import model.SimulationSystem;
import model.Vehicle;

/**
 * Dispatch panel shown next to the Traffic Map, so the operator attends incidents while watching the
 * vehicles move (RF-6, RF-7, RF-8, RF-14). Every action returns the text for the screen and every rule
 * that fails arrives as an exception of the package {@code exceptions} with the reason.
 * <p>It does not use JavaFX, so the flow is tested with JUnit. It reuses {@link DispatchActions}.</p>
 */
public final class MapDispatchActions {

    private MapDispatchActions() {
    }

    /**
     * "Atender siguiente": the most urgent incident gets the best available vehicle.
     * <p>Time: O(log n + v) (heap of incidents plus the candidate vehicles). Space: O(v).</p>
     *
     * @throws EmptyStructureException    if there are no active incidents
     * @throws InvalidAssignmentException if there is no simulation or no vehicle can attend it
     */
    public static String attendNext(SimulationSystem system) {
        Incident attended = actions(system).attendNext();
        return "Se atiende el incidente más prioritario: " + attended.getId() + " con el vehículo "
                + attended.getAssignedVehicleId() + " (va en camino).";
    }

    /**
     * Assigns the vehicle suggested by the dispatch manager to the selected incident.
     * <p>Time: O(v) candidates plus the route on the graph. Space: O(v).</p>
     *
     * @throws exceptions.SGMMSException with the reason if nothing is selected or no vehicle can go
     */
    public static String assignSuggested(SimulationSystem system, String incidentId) {
        DispatchActions actions = actions(system);
        String id = selected(incidentId);
        Vehicle candidate = actions.suggest(id);
        actions.assign(candidate.getId(), id);
        return "Vehículo " + candidate.getId() + " asignado a " + id + ": va en camino.";
    }

    /**
     * The vehicle arrives: the selected incident goes to "en proceso".
     * <p>Time: O(1) average. Space: O(1).</p>
     */
    public static String startAttention(SimulationSystem system, String incidentId) {
        DispatchActions actions = actions(system);
        String id = selected(incidentId);
        actions.startAttention(id);
        return "Atención iniciada: " + id + " está en proceso.";
    }

    /**
     * Resolves the selected incident and adds the points to the operator.
     * <p>Time: O(log n) average (BST and heap removal). Space: O(h).</p>
     */
    public static String resolve(SimulationSystem system, String incidentId) {
        DispatchActions actions = actions(system);
        String id = selected(incidentId);
        ScoreResult score = actions.resolve(id);
        return "Incidente " + id + " resuelto; el vehículo queda disponible."
                + (score == null ? "" : " +" + score.getPoints() + " puntos (total " + score.getUpdatedScore() + ").");
    }

    /**
     * Active incident on a cell of the map, so a click on the map selects it in the panel.
     * <p>Time: O(n) over the active incidents. Space: O(n) for the copy of the list.</p>
     *
     * @return the ID of the incident, or null if the cell has none (or there is no simulation)
     */
    public static String incidentAt(SimulationSystem system, Position cell) {
        if (system == null || cell == null) {
            return null;
        }
        for (Incident incident : system.getIncidentManager().getActiveIncidents()) {
            if (cell.equals(incident.getLocation())) {
                return incident.getId();
            }
        }
        return null;
    }

    private static DispatchActions actions(SimulationSystem system) {
        if (system == null) {
            throw new InvalidAssignmentException("El despacho desde el mapa necesita la simulación cargada desde los JSON.");
        }
        return new DispatchActions(system);
    }

    private static String selected(String incidentId) {
        if (incidentId == null || incidentId.isBlank()) {
            throw new InvalidIncidentException("Selecciona un incidente de la lista o haz clic sobre él en el mapa.");
        }
        return incidentId.trim();
    }
}
