package model;

import java.io.Serializable;
import java.util.Comparator;

/**
 * Order of the candidate vehicles for one incident (RF28), used by the priority queue of
 * {@link DispatchManager#suggestVehicle(String)}. Convention of the structures:
 * {@code compare(a, b) > 0} means <b>a is a better candidate than b</b>.
 * <ol>
 *   <li>Natural type first (ambulance before patrol for an accident), see {@link VehicleCompatibility#rank}.</li>
 *   <li>Closer to the incident (Manhattan distance). In Delivery 2 it is replaced by the graph distance.</li>
 *   <li>Smaller ID, as a deterministic tiebreak.</li>
 * </ol>
 * <p>Time O(1), space O(1).</p>
 */
public class VehicleCandidateOrder implements Comparator<Vehicle>, Serializable {

    private static final long serialVersionUID = 1L;

    private final Incident incident;

    public VehicleCandidateOrder(Incident incident) {
        this.incident = incident;
    }

    @Override
    public int compare(Vehicle a, Vehicle b) {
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

    /** Manhattan distance between the vehicle and the incident. */
    int distance(Vehicle v) {
        return Math.abs(v.getPosition().getX() - incident.getLocation().getX())
                + Math.abs(v.getPosition().getY() - incident.getLocation().getY());
    }
}
