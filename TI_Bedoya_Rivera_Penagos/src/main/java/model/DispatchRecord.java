package model;

import model.structures.LinkedList;

import java.io.Serializable;

/**
 * Routing decision taken when a vehicle was dispatched to an incident (CyED RF32 and RF35): the Dijkstra
 * route and its cost, and the optimum (minimum Floyd-Warshall distance among the vehicles that could
 * have been sent). Immutable.
 * <ul>
 *   <li>Estimated attention time = (dispatch second - generation second) + routeCost / VEHICLE_SPEED.</li>
 *   <li>Optimal: routeCost is the minimum (with a 1e-9 tolerance).</li>
 *   <li>Wasteful: routeCost &gt; {@link #WASTE_RATIO} x optimum.</li>
 * </ul>
 */
public class DispatchRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** A route is wasteful when its cost is above this ratio times the optimum. */
    public static final double WASTE_RATIO = 1.5;

    /** Road-weight units travelled by a vehicle per simulation second. */
    public static final double VEHICLE_SPEED = 1.0;

    private static final double EPSILON = 1e-9;

    private final String incidentId;
    private final String vehicleId;
    private final LinkedList<Position> route;
    private final double routeCost;
    private final double optimalCost;
    private final int generationTime;
    private final int assignedAt;

    /**
     * @throws IllegalArgumentException if an ID is null, a cost is negative, NaN or infinite, or the
     *                                  dispatch second is before the generation second
     */
    public DispatchRecord(String incidentId, String vehicleId, LinkedList<Position> route, double routeCost,
                          double optimalCost, int generationTime, int assignedAt) {
        if (incidentId == null || vehicleId == null) {
            throw new IllegalArgumentException("El registro de despacho necesita el incidente y el vehículo.");
        }
        if (!validCost(routeCost) || !validCost(optimalCost)) {
            throw new IllegalArgumentException("Los costos de la ruta deben ser números finitos no negativos.");
        }
        if (assignedAt < generationTime) {
            throw new IllegalArgumentException("El despacho no puede ser anterior a la generación del incidente.");
        }
        this.incidentId = incidentId;
        this.vehicleId = vehicleId;
        this.route = route == null ? new LinkedList<>() : route;
        this.routeCost = routeCost;
        this.optimalCost = optimalCost;
        this.generationTime = generationTime;
        this.assignedAt = assignedAt;
    }

    private static boolean validCost(double cost) {
        return cost >= 0 && !Double.isInfinite(cost);
    }

    public String getIncidentId() {
        return incidentId;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    /** @return the planned route, from the vehicle position to the incident. */
    public LinkedList<Position> getRoute() {
        return route;
    }

    /** @return Dijkstra cost of the route (congestion included). */
    public double getRouteCost() {
        return routeCost;
    }

    /** @return minimum Floyd-Warshall distance among the vehicles that could have been sent. */
    public double getOptimalCost() {
        return optimalCost;
    }

    public int getAssignedAt() {
        return assignedAt;
    }

    /** @return routeCost / VEHICLE_SPEED. Time O(1). */
    public double getEstimatedTravelTime() {
        return routeCost / VEHICLE_SPEED;
    }

    /** @return seconds waited until the dispatch plus the travel time. Time: best, average and worst O(1). Space O(1). */
    public double getEstimatedAttentionTime() {
        return (assignedAt - generationTime) + getEstimatedTravelTime();
    }

    /** @return true if the dispatched vehicle had the minimum cost. Time: best, average and worst O(1). Space O(1). */
    public boolean isOptimal() {
        return routeCost <= optimalCost + EPSILON;
    }

    /** @return true if the cost is significantly above the optimum (more than WASTE_RATIO times). Time: best, average and worst O(1). */
    public boolean isWasteful() {
        return routeCost > optimalCost * WASTE_RATIO + EPSILON;
    }

    @Override
    public String toString() {
        return vehicleId + " -> " + incidentId + " (costo " + routeCost + ", óptimo " + optimalCost + ")";
    }
}
