package model;

import exceptions.InvalidMapException;
import exceptions.InvalidPositionException;
import model.structures.DistanceMatrix;

/**
 * Response-time matrix of the city (CyED RF33): least-cost distances between every pair of zones,
 * precomputed with Floyd-Warshall on the adjacency-matrix representation of the road network.
 * <p>The matrix is recomputed lazily: every query compares the revision of the network with the one
 * used for the last computation, and only when it changed (a road was blocked or unblocked, or a weight
 * changed) Floyd-Warshall runs again. While the network does not change every query is O(1).</p>
 * <p><b>Trade-off</b>: Floyd-Warshall costs O(V³) time and O(V²) space once per change and then answers
 * any pair in O(1); Dijkstra on demand costs O((V + E) log V) per query and O(V) space. The matrix pays
 * off when many queries happen between two changes (the Monitoring Center indicator and the vehicle
 * suggestion query it constantly); Dijkstra is still used for the single route of a dispatch (RF32).</p>
 */
public class ResponseTimeMatrix {

    /** Road-weight units travelled per simulation second. */
    public static final double RESPONSE_SPEED = 1.0;

    private final RoadNetworkAnalyzer network;
    private DistanceMatrix<Position> distances;
    private int computedRevision = -1;
    private int recomputations;

    /**
     * @throws InvalidMapException if the network is null
     */
    public ResponseTimeMatrix(RoadNetworkAnalyzer network) throws InvalidMapException {
        if (network == null) {
            throw new InvalidMapException("La red vial de la matriz de tiempos no puede ser nula.");
        }
        this.network = network;
    }

    /**
     * Least-cost distance between two zones.
     * <p>Time: best O(1) and average O(1) (hash lookup of the two vertices + matrix cell) while the
     * network does not change; worst O(V³), the first query after a change runs Floyd-Warshall.
     * Space: O(V²) for the matrix.</p>
     *
     * @return the distance, or {@code Double.POSITIVE_INFINITY} if there is no route
     * @throws InvalidPositionException if a zone is null, outside the map or an obstacle
     */
    public double getDistance(Position from, Position to) throws InvalidPositionException {
        requireZone(from);
        requireZone(to);
        return current().getDistance(from, to);
    }

    /**
     * "Estimated response time per zone" indicator: time from the Monitoring Center to the zone.
     * <p>Time: best O(1), average O(1) (one {@link #getDistance} with the matrix up to date); worst
     * O(V³) after a change of the network. Space: O(1).</p>
     *
     * @return distance / {@link #RESPONSE_SPEED}, infinite if the zone cannot be reached
     * @throws InvalidPositionException if the zone is null, outside the map or an obstacle
     */
    public double getResponseTime(Position zone) throws InvalidPositionException {
        return getDistance(network.getMonitoringCenter(), zone) / RESPONSE_SPEED;
    }

    /** @return how many times Floyd-Warshall has been run. Time O(1). */
    public int getRecomputations() {
        return recomputations;
    }

    private DistanceMatrix<Position> current() {
        if (distances == null || computedRevision != network.getRevision()) {
            distances = network.getMatrixGraph().floydWarshall();
            computedRevision = network.getRevision();
            recomputations++;
        }
        return distances;
    }

    private void requireZone(Position zone) throws InvalidPositionException {
        if (!network.containsZone(zone)) {
            throw new InvalidPositionException("La zona " + zone + " no existe en la red vial.");
        }
    }
}
