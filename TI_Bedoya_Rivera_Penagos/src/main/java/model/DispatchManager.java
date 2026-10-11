package model;

import exceptions.IncidentNotFoundException;
import exceptions.IncompatibleVehicleException;
import exceptions.InvalidAssignmentException;
import exceptions.VehicleNotAvailableException;

import java.util.Objects;

/**
 * Coordinates incidents and vehicles: suggests and assigns vehicles (RF-7).
 * It never changes an incident by itself: it always goes through IncidentManager.updateIncident,
 * which validates every transition (N7). The IncidentManager must have been created with the
 * VehicleManager as its VehicleLookup, and the VehicleManager with an IncidentLookup.
 */
public class DispatchManager {

    private final IncidentManager incidents;
    private final VehicleManager vehicles;

    public DispatchManager(IncidentManager incidents, VehicleManager vehicles) {
        this.incidents = Objects.requireNonNull(incidents, "incidents");
        this.vehicles = Objects.requireNonNull(vehicles, "vehicles");
    }

    /**
     * Proposes the most suitable vehicle for an incident. It is only a suggestion: nothing changes.
     * Among the AVAILABLE and compatible vehicles it prefers the natural type (ambulance for an accident
     * before a patrol), then the closest one (Manhattan distance), then the smallest ID.
     * <p>Time: O(v) with v registered vehicles (plus O(1) average for the incident lookup). Space: O(1).</p>
     *
     * @return the candidate, or null if there is none (or the incident is no longer PENDING without a vehicle)
     * @throws IncidentNotFoundException if the incident does not exist
     */
    public Vehicle suggestVehicle(String incidentId) throws IncidentNotFoundException {
        Incident incident = incidents.findIncidentById(incidentId);
        if (incident.getStatus() != IncidentStatus.PENDING || incident.getAssignedVehicleId() != null) {
            return null;
        }
        Vehicle best = null;
        int bestRank = 0;
        int bestDistance = 0;
        for (Vehicle vehicle : vehicles.getAllVehicles()) {
            if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
                continue;
            }
            int rank = VehicleCompatibility.rank(vehicle.getType(), incident.getType());
            if (rank < 0) {
                continue;
            }
            int distance = Math.abs(vehicle.getPosition().getX() - incident.getLocation().getX())
                    + Math.abs(vehicle.getPosition().getY() - incident.getLocation().getY());
            boolean better = best == null
                    || rank < bestRank
                    || (rank == bestRank && distance < bestDistance)
                    || (rank == bestRank && distance == bestDistance && vehicle.getId().compareTo(best.getId()) < 0);
            if (better) {
                best = vehicle;
                bestRank = rank;
                bestDistance = distance;
            }
        }
        return best;
    }

    /**
     * Assigns an AVAILABLE and compatible vehicle to a PENDING incident that has no vehicle yet.
     * The data is validated first (so an invalid pair is always reported) and then, only if the operator
     * confirmed, the vehicle goes EN_ROUTE and the incident records it. The incident stays PENDING
     * until startAttention. Nothing changes if anything is rejected.
     * <p>Time: O(1) average (two hash lookups) plus the update of the incident, O(log n) average. Space: O(1).</p>
     *
     * @param confirmed whether the operator confirmed the assignment
     * @return true if the assignment was applied, false if the operator did not confirm
     * @throws RuntimeException one of: VehicleNotFoundException, IncidentNotFoundException,
     *                        InvalidAssignmentException (incident resolved, in progress or already with a vehicle),
     *                        VehicleNotAvailableException, IncompatibleVehicleException
     */
    public boolean assignVehicle(String vehicleId, String incidentId, boolean confirmed) throws SGMMSException {
        Vehicle vehicle = vehicles.findVehicleById(vehicleId);
        Incident incident = incidents.findIncidentById(incidentId);

        if (incident.getStatus() != IncidentStatus.PENDING) {
            throw new InvalidAssignmentException("El incidente " + incidentId + " está en estado "
                    + incident.getStatus() + " y no admite una nueva asignación.");
        }
        if (incident.getAssignedVehicleId() != null) {
            throw new InvalidAssignmentException("El incidente " + incidentId + " ya tiene asignado el vehículo "
                    + incident.getAssignedVehicleId() + ".");
        }
        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            throw new VehicleNotAvailableException(vehicleId);
        }
        if (!VehicleCompatibility.isCompatible(vehicle.getType(), incident.getType())) {
            throw new IncompatibleVehicleException("Un vehículo de tipo " + vehicle.getType()
                    + " no puede atender un incidente de tipo " + incident.getType() + ".");
        }
        if (!confirmed) {
            return false;
        }

        incidents.updateIncident(incidentId, null, vehicleId, null);
        try {
            vehicles.changeVehicleStatus(vehicleId, VehicleStatus.EN_ROUTE, incidentId);
        } catch (SGMMSException e) {
            incident.setAssignedVehicleId(null); // undo, so both entities stay consistent
            throw e;
        }
        return true;
    }
}
