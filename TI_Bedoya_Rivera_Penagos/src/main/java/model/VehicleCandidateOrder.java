package model;

import java.io.Serializable;
import java.util.Comparator;

/**
 * Order of the candidate vehicles for one incident (RF28), used by the priority queue of
 * {@link DispatchManager#suggestVehicle(String)}. Convention of the structures:
 * {@code compare(a, b) > 0} means <b>a is a better candidate than b</b>.
 * <p>Without a response matrix (no road network):</p>
 * <ol>
 *   <li>Only the type of the incident is a candidate (patrol: robbery, fire truck: fire, ambulance:
 *       accident), see {@link VehicleCompatibility#rank}.</li>
 *   <li>Closer to the incident (Manhattan distance).</li>
 *   <li>Smaller ID, as a deterministic tiebreak.</li>
 * </ol>
 * <p>With a {@link ResponseTimeMatrix} (CyED RF33) the candidate is refined by the precomputed graph
 * distance: smaller Floyd-Warshall distance first, then natural type, then smaller ID. The graph
 * distance follows the real roads (obstacles and congestion), unlike Manhattan.</p>
 * <p>compare: best O(1) (different rank, or different graph distance), average O(1), worst O(1) plus the
 * O(V³) recomputation of the matrix when the network changed just before. Space O(1).</p>
 */
public class VehicleCandidateOrder implements Comparator<Vehicle>, Serializable {

    private static final long serialVersionUID = 1L;

    private final Incident incident;
    private final transient ResponseTimeMatrix matrix;

    public VehicleCandidateOrder(Incident incident) {
        this(incident, null);
    }

    /**
     * Order refined with the graph distance (CyED RF33).
     * <p>Time: best, average and worst O(1): it only stores the references. Space: O(1).</p>
     *
     * @param matrix precomputed distances of the road network; null to use the Manhattan distance
     */
    public VehicleCandidateOrder(Incident incident, ResponseTimeMatrix matrix) {
        this.incident = incident;
        this.matrix = matrix;
    }

    /**
     * Compares two candidates; a positive result means that a is the better one.
     * <p>Time: best O(1) (they differ in the first criterion), average O(1) (each criterion is a constant
     * comparison; the graph distance is one cell of the Floyd-Warshall matrix), worst O(V³) only for the
     * first comparison after a change of the network, when the matrix is recomputed. Space: O(1).</p>
     */
    @Override
    public int compare(Vehicle a, Vehicle b) {
        if (matrix != null) {
            int byGraph = Double.compare(graphDistance(b), graphDistance(a)); // smaller distance = better
            if (byGraph != 0) {
                return byGraph;
            }
        }
        int byRank = Integer.compare(rank(b), rank(a)); // smaller rank = better
        if (byRank != 0) {
            return byRank;
        }
        int byDistance = Integer.compare(distance(b), distance(a)); // smaller distance = better
        if (byDistance != 0) {
            return byDistance;
        }
        return b.getId().compareTo(a.getId()); // smaller ID = better
    }

    private int rank(Vehicle v) {
        return VehicleCompatibility.rank(v.getType(), incident.getType());
    }

    /** Precomputed least-cost distance from the vehicle to the incident. Time O(1). */
    double graphDistance(Vehicle v) {
        return matrix.getDistance(v.getPosition(), incident.getLocation());
    }

    /** Manhattan distance between the vehicle and the incident. */
    int distance(Vehicle v) {
        return Math.abs(v.getPosition().getX() - incident.getLocation().getX())
                + Math.abs(v.getPosition().getY() - incident.getLocation().getY());
    }
}
