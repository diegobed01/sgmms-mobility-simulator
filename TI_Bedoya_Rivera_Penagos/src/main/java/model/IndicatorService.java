package model;

import exceptions.InvalidIndicatorDataException;
import model.structures.LinkedList;

/**
 * Keeps the indicators of the Monitoring Center up to date (RF-13).
 * Methods are synchronized because the simulation threads refresh it while the view reads it.
 */
public class IndicatorService {

    private Indicators indicators = new Indicators(0, 0, 0, 0, 0, 0);
    private ResponseTimeMatrix matrix; // last matrix used, for the per-zone query

    /** Creates the service with every indicator in 0. Time O(1), space O(1). */
    public IndicatorService() {
    }

    /** @return the last valid snapshot of the indicators. Time O(1). */
    public synchronized Indicators getIndicators() {
        return indicators;
    }

    /**
     * Recalculates the indicators from the active incidents, the vehicles and the operator score.
     * If the data is invalid the previous values are kept.
     * <p>Time: O(i + v) for i incidents and v vehicles. Space: O(1).</p>
     *
     * @throws InvalidIndicatorDataException if a list is null or has a null element, the score is
     *                                       negative, or an incident is RESOLVED (not active)
     */
    public synchronized void refresh(LinkedList<Incident> incidents, LinkedList<Vehicle> vehicles, int score)
            throws InvalidIndicatorDataException {
        if (incidents == null) {
            throw new InvalidIndicatorDataException("La lista de incidentes no puede ser nula.");
        }
        if (vehicles == null) {
            throw new InvalidIndicatorDataException("La lista de vehículos no puede ser nula.");
        }
        if (score < 0) {
            throw new InvalidIndicatorDataException("El puntaje no puede ser negativo: " + score + ".");
        }
        int accidents = 0;
        int robberies = 0;
        int fires = 0;
        int total = 0;
        for (Incident incident : incidents) {
            if (incident == null) {
                throw new InvalidIndicatorDataException("La lista de incidentes contiene un elemento nulo.");
            }
            if (incident.getStatus() == IncidentStatus.RESOLVED) {
                throw new InvalidIndicatorDataException(
                        "El incidente " + incident.getId() + " está resuelto y no es un incidente activo.");
            }
            total++;
            switch (incident.getType()) {
                case ACCIDENT: accidents++; break;
                case ROBBERY: robberies++; break;
                default: fires++; break;
            }
        }
        int available = 0;
        for (Vehicle vehicle : vehicles) {
            if (vehicle == null) {
                throw new InvalidIndicatorDataException("La lista de vehículos contiene un elemento nulo.");
            }
            if (vehicle.getStatus() == VehicleStatus.AVAILABLE) {
                available++;
            }
        }
        indicators = new Indicators(total, accidents, robberies, fires, available, score);
    }

    /**
     * Recalculates the indicators including the ones computed on the city graph:
     * <ul>
     *   <li>coverage of the Monitoring Center (CyED RF30): percentage of zones reached by the BFS;</li>
     *   <li>average estimated response time to the active incidents (CyED RF33a), read from the
     *       Floyd-Warshall matrix in O(1) per incident; incidents that cannot be reached are counted
     *       apart and left out of the average.</li>
     * </ul>
     * If the data is invalid the previous values are kept.
     * <p>Time: best and average O(i + v) when the network did not change (BFS and matrix cached);
     * worst O(i + v + V³) when the matrix must be recomputed. Space: O(1) besides the caches.</p>
     *
     * @throws InvalidIndicatorDataException as {@link #refresh(LinkedList, LinkedList, int)}, or if the
     *                                       network or the matrix is null
     */
    public synchronized void refresh(LinkedList<Incident> incidents, LinkedList<Vehicle> vehicles, int score,
                                     RoadNetworkAnalyzer network, ResponseTimeMatrix matrix)
            throws InvalidIndicatorDataException {
        if (network == null) {
            throw new InvalidIndicatorDataException("La red vial no puede ser nula.");
        }
        if (matrix == null) {
            throw new InvalidIndicatorDataException("La matriz de tiempos de respuesta no puede ser nula.");
        }
        refresh(incidents, vehicles, score); // validates and computes the RF-13 counters
        Indicators basic = indicators;
        double sum = 0;
        int reachable = 0;
        int unreachable = 0;
        for (Incident incident : incidents) {
            double time = matrix.getResponseTime(incident.getLocation());
            if (Double.isInfinite(time)) {
                unreachable++;
            } else {
                sum += time;
                reachable++;
            }
        }
        indicators = new Indicators(basic.getTotalIncidents(), basic.getAccidents(), basic.getRobberies(),
                basic.getFires(), basic.getAvailableVehicles(), basic.getScore(), network.getCoveragePercentage(),
                reachable == 0 ? 0.0 : sum / reachable, unreachable);
        this.matrix = matrix;
    }

    /**
     * "Estimated response time per zone" indicator (CyED RF33a): time from the Monitoring Center to the zone.
     * <p>Time: O(1) in the best and average case (matrix up to date); O(V³) worst case, the first query
     * after the network changed. Space: O(1).</p>
     *
     * @throws InvalidIndicatorDataException if the indicators were never refreshed with a network
     * @throws exceptions.InvalidPositionException if the zone is not a walkable cell
     */
    public synchronized double getZoneResponseTime(Position zone) throws InvalidIndicatorDataException {
        if (matrix == null) {
            throw new InvalidIndicatorDataException("Los indicadores aún no se calcularon sobre la red vial.");
        }
        return matrix.getResponseTime(zone);
    }
}
