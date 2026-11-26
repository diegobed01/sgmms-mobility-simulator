package controller;

import exceptions.InvalidAssignmentException;
import exceptions.InvalidIncidentException;
import model.DispatchManager;
import model.Incident;
import model.IncidentStatus;
import model.ScoreResult;
import model.SimulationSystem;
import model.Vehicle;

/**
 * Actions of the dispatch panel of the "Incidentes" screen: propose a vehicle, assign it, start and finish
 * the attention and attend the most urgent incident (RF-6, RF-7, RF-8, RF-14).
 * <p>
 * It does not use JavaFX, so the whole flow can be tested with JUnit. With the shared
 * {@link SimulationSystem} the assignment plans the route on the road graph and the resolution adds the
 * points to the operator; without it (screen opened alone) it works over a {@link DispatchManager} and
 * there is no score.
 * </p>
 * <p>Every rule that fails arrives as an exception of the package {@code exceptions} with a clear message;
 * the screen shows it and keeps running.</p>
 */
public class DispatchActions {

    private final SimulationSystem system;
    private final DispatchManager dispatch;

    /** Actions over the shared simulation (route on the graph and score). */
    public DispatchActions(SimulationSystem system) {
        if (system == null) {
            throw new IllegalArgumentException("La simulación no puede ser nula.");
        }
        this.system = system;
        this.dispatch = system.getDispatchManager();
    }

    /** Actions over a dispatch manager of its own (no score). */
    public DispatchActions(DispatchManager dispatch) {
        if (dispatch == null) {
            throw new IllegalArgumentException("El gestor de despacho no puede ser nulo.");
        }
        this.system = null;
        this.dispatch = dispatch;
    }

    /**
     * Proposes the best available and compatible vehicle for a pending incident.
     *
     * @return the proposed vehicle, never null
     * @throws InvalidIncidentException   if the ID is empty
     * @throws InvalidAssignmentException if there is no vehicle to propose (the incident is already
     *                                    attended or no available vehicle can attend it)
     */
    public Vehicle suggest(String incidentId) {
        Vehicle candidate = dispatch.suggestVehicle(IncidentForm.requiredId(incidentId, "incidente"));
        if (candidate == null) {
            throw new InvalidAssignmentException("No hay un vehículo disponible y compatible para proponer al "
                    + "incidente " + incidentId.trim() + " (o el incidente ya tiene vehículo).");
        }
        return candidate;
    }

    /**
     * Assigns the vehicle confirmed by the operator. The vehicle goes "en camino" and, with the shared
     * simulation, follows its route on the map.
     *
     * @throws exceptions.SGMMSException with the reason if the IDs are empty or unknown, the vehicle is not
     *                                   available, its type cannot attend the incident or there is no route
     */
    public void assign(String vehicleId, String incidentId) {
        String vehicle = IncidentForm.requiredId(vehicleId, "vehículo");
        String incident = IncidentForm.requiredId(incidentId, "incidente");
        if (system != null) {
            system.assign(vehicle, incident);
        } else {
            dispatch.assignVehicle(vehicle, incident, true);
        }
    }

    /**
     * The vehicle arrives: the incident goes to "en proceso". (The shared simulation also does it by itself
     * when the vehicle reaches the incident.)
     */
    public void startAttention(String incidentId) {
        String incident = IncidentForm.requiredId(incidentId, "incidente");
        if (system != null) {
            system.startAttention(incident);
        } else {
            dispatch.startAttention(incident);
        }
    }

    /**
     * Finishes the attention: the incident is resolved and the vehicle is available again.
     *
     * @return the points obtained, or null without the shared simulation
     */
    public ScoreResult resolve(String incidentId) {
        String incident = IncidentForm.requiredId(incidentId, "incidente");
        if (system != null) {
            return system.resolve(incident);
        }
        dispatch.resolveIncident(incident);
        return null;
    }

    /**
     * "Actualizar" with the state "En proceso" or "Resuelto". Both go through the dispatch, like the
     * buttons of the panel, so the vehicle is assigned or freed and the resolution adds the points to the
     * operator (RF-14). Before, they only changed the state of the incident and the score did not change.
     *
     * @param incident  the incident selected in the table
     * @param status    IN_PROGRESS or RESOLVED
     * @param vehicleId vehicle to assign when the incident still has none (only for IN_PROGRESS)
     * @return the points obtained when it is resolved with the shared simulation, otherwise null
     * @throws InvalidIncidentException if the incident is null, the state is another one, or it goes to
     *                                  "En proceso" without a vehicle
     * @throws exceptions.SGMMSException with the reason if the dispatch rejects the change
     */
    public ScoreResult changeStatus(Incident incident, IncidentStatus status, String vehicleId) {
        if (incident == null) {
            throw new InvalidIncidentException("Selecciona un incidente de la tabla o búscalo por su ID.");
        }
        if (status == IncidentStatus.RESOLVED) {
            return resolve(incident.getId());
        }
        if (status != IncidentStatus.IN_PROGRESS) {
            throw new InvalidIncidentException("Por el despacho solo se pasa a En proceso o Resuelto.");
        }
        if (incident.getAssignedVehicleId() == null) {
            if (vehicleId == null || vehicleId.trim().isEmpty()) {
                throw new InvalidIncidentException("Para pasar a En proceso escribe el vehículo que lo atiende "
                        + "(o usa Sugerir vehículo).");
            }
            assign(vehicleId, incident.getId());
        }
        startAttention(incident.getId());
        return null;
    }

    /** @return whether "Actualizar" must use {@link #changeStatus} for this state. */
    public static boolean goesThroughDispatch(IncidentStatus status) {
        return status == IncidentStatus.IN_PROGRESS || status == IncidentStatus.RESOLVED;
    }

    /** "Atender siguiente": the most urgent incident gets the best vehicle. */
    public Incident attendNext() {
        return system != null ? system.dispatchNext() : dispatch.attendNext();
    }

    /** @return the accumulated score of the operator, or 0 without the shared simulation. */
    public int getScore() {
        return system == null ? 0 : system.getOperator().getScore();
    }

    /** @return whether the actions work over the shared simulation. */
    public boolean isShared() {
        return system != null;
    }
}
