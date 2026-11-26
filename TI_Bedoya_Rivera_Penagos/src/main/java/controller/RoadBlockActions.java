package controller;

import exceptions.InvalidMapException;
import model.Incident;
import model.Position;
import model.SimulationSystem;
import model.structures.LinkedList;

/**
 * Blocked roads from the "Mapa de tráfico" (CyED RF31): the operator blocks or unblocks the road between
 * two cells and the answer says, with DFS, how many connected components the city has and which active
 * incidents are left in a component without an AVAILABLE vehicle.
 * <p>A blocked road disappears from both representations of the graph, so the next Dijkstra route, the
 * Floyd-Warshall response matrix and the emergency corridors no longer use it.</p>
 * <p>It does not use JavaFX: the map screen passes the two cells of its fields and shows the answer.</p>
 */
public final class RoadBlockActions {

    private RoadBlockActions() {
        // only static methods
    }

    /**
     * Blocks the road a-b.
     * <p>Time: best O(1) when the road was already blocked; average and worst O(V + E + i + v): the edge is
     * removed in O(deg) and one DFS finds the components and the isolated incidents. Space: O(V).</p>
     *
     * @return the answer for the operator
     * @throws InvalidMapException if there is no simulation or no road joins the two cells
     */
    public static String block(SimulationSystem system, Position a, Position b) throws InvalidMapException {
        requireSystem(system);
        synchronized (system) {
            if (system.getNetwork().isBlocked(a, b)) {
                return "La vía " + a + " - " + b + " ya estaba bloqueada. " + networkState(system);
            }
            int rerouted = system.blockRoad(a, b);
            String routes = rerouted == 0 ? "" : rerouted == 1 ? "1 vehículo en camino cambió de ruta. "
                    : rerouted + " vehículos en camino cambiaron de ruta. ";
            return "Vía " + a + " - " + b + " bloqueada. " + routes + networkState(system);
        }
    }

    /**
     * Unblocks the road a-b, restoring it with its current weight.
     * <p>Time: best O(1) when the road was not blocked; average and worst O(V + E + i + v). Space: O(V).</p>
     *
     * @return the answer for the operator
     * @throws InvalidMapException if there is no simulation or no road joins the two cells
     */
    public static String unblock(SimulationSystem system, Position a, Position b) throws InvalidMapException {
        requireSystem(system);
        synchronized (system) {
            if (system.getNetwork().findRoad(a, b) == null) {
                system.unblockRoad(a, b); // throws InvalidMapException naming the road
            }
            if (!system.getNetwork().isBlocked(a, b)) {
                return "La vía " + a + " - " + b + " no estaba bloqueada. " + networkState(system);
            }
            system.unblockRoad(a, b);
            return "Vía " + a + " - " + b + " desbloqueada. " + networkState(system);
        }
    }

    /** Components of the city (DFS) and the incidents without an available vehicle in their component. */
    private static String networkState(SimulationSystem system) {
        int components = system.getNetwork().getComponents().size();
        StringBuilder text = new StringBuilder("La red vial tiene ").append(components)
                .append(components == 1 ? " componente." : " componentes.");
        LinkedList<Incident> isolated = system.getIsolatedIncidents();
        if (isolated.isEmpty()) {
            text.append(" Todos los incidentes activos tienen un vehículo disponible que puede llegar.");
        } else {
            text.append(" Incidentes sin vehículo disponible en su componente:");
            for (Incident incident : isolated) {
                text.append(' ').append(incident.getId()).append(' ').append(incident.getLocation());
            }
            text.append('.');
        }
        return text.toString();
    }

    private static void requireSystem(SimulationSystem system) {
        if (system == null) {
            throw new InvalidMapException("El bloqueo de vías necesita la simulación cargada desde los JSON.");
        }
    }
}
