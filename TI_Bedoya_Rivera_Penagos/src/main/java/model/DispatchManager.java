package model;

import exceptions.EmptyStructureException;
import exceptions.IncidentNotFoundException;
import exceptions.IncompatibleVehicleTypeException;
import exceptions.InvalidAssignmentException;
import exceptions.InvalidStatusTransitionException;
import exceptions.VehicleNotAvailableException;
import exceptions.VehicleNotFoundException;
import model.structures.PriorityQueue;
import model.structures.Stack;

import java.util.Objects;

/**
 * Coordinates incidents and vehicles: suggests and assigns vehicles (RF-7) and controls the attention
 * of an incident until it is resolved (RF-8).
 * It never changes an incident by itself: it always goes through IncidentManager.updateIncident,
 * which validates every transition (N7). The IncidentManager must have been created with the
 * VehicleManager as its VehicleLookup, and the VehicleManager with an IncidentLookup.
 * <p>
 * Every management action of the operator (assign, start attention, resolve) is pushed in a
 * {@link Stack} so the Incident Panel can show the "last action" (CyED RF22).
 * </p>
 */
public class DispatchManager {

    private final IncidentManager incidents;
    private final VehicleManager vehicles;
    private final Stack<OperatorAction> actionHistory = new Stack<>();
    private SimulationEventQueue eventQueue;
    private ResolutionListener resolutionListener;

    public DispatchManager(IncidentManager incidents, VehicleManager vehicles) {
        this.incidents = Objects.requireNonNull(incidents, "incidents");
        this.vehicles = Objects.requireNonNull(vehicles, "vehicles");
    }

    /** Connects the events queue (RF24) here and in the IncidentManager. */
    public void setEventQueue(SimulationEventQueue eventQueue) {
        this.eventQueue = eventQueue;
        incidents.setEventQueue(eventQueue);
    }

    /**
     * Connects the road network (CyED RF32/RF33): assignments get a Dijkstra route and suggestions use
     * the Floyd-Warshall response matrix. Not implemented yet.
     */
    public void setRoadNetwork(RoadNetworkAnalyzer network) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** @return the response matrix built from the road network, or null without network. Not implemented yet. */
    public ResponseTimeMatrix getResponseMatrix() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** @return the routing record of the dispatch of an incident, or null. Not implemented yet. */
    public DispatchRecord getDispatchRecord(String incidentId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Listener notified every time an incident is resolved (e.g. the score calculator, RF-14). */
    public void setResolutionListener(ResolutionListener resolutionListener) {
        this.resolutionListener = resolutionListener;
    }

    private void publish(EventType type, String message) {
        if (eventQueue != null) {
            eventQueue.publish(type, message, incidents.getClock().getSeconds());
        }
    }

    private void pushAction(ActionType type, String incidentId, String vehicleId) {
        actionHistory.push(new OperatorAction(type, incidentId, vehicleId, incidents.getClock().getSeconds()));
    }

    // ================================================================ suggestion (RF-7, CyED RF28)

    /**
     * Proposes the most suitable vehicle for an incident. It is only a suggestion: nothing changes.
     * The AVAILABLE and compatible vehicles are inserted in a priority queue ordered by
     * {@link VehicleCandidateOrder}: natural type first (ambulance for an accident before a patrol),
     * then the closest one (Manhattan distance), then the smallest ID. The candidate is the top of the heap.
     * <p>Time: O(v log v) with v registered vehicles (v insertions in the heap) + O(1) peek, plus O(1)
     * average for the incident lookup. Space: O(v) for the heap.</p>
     *
     * @return the candidate, or null if there is none (or the incident is no longer PENDING without a vehicle)
     * @throws IncidentNotFoundException if the incident does not exist
     */
    public Vehicle suggestVehicle(String incidentId) throws IncidentNotFoundException {
        Incident incident = incidents.findIncidentById(incidentId);
        if (incident.getStatus() != IncidentStatus.PENDING || incident.getAssignedVehicleId() != null) {
            return null;
        }
        PriorityQueue<Vehicle> candidates = new PriorityQueue<>(new VehicleCandidateOrder(incident));
        for (Vehicle vehicle : vehicles.getAllVehicles()) {
            if (vehicle.getStatus() == VehicleStatus.AVAILABLE
                    && VehicleCompatibility.isCompatible(vehicle.getType(), incident.getType())) {
                candidates.insert(vehicle);
            }
        }
        return candidates.isEmpty() ? null : candidates.peekMax();
    }

    // ================================================================ assignment (RF-7)

    /**
     * Assigns an AVAILABLE and compatible vehicle to a PENDING incident that has no vehicle yet.
     * The data is validated first (so an invalid pair is always reported) and then, only if the operator
     * confirmed, the vehicle goes EN_ROUTE and the incident records it (and leaves the dispatch queue).
     * The incident stays PENDING until startAttention. Nothing changes if anything is rejected.
     * <p>Time: O(1) average (two hash lookups) plus the update of the incident, O(n) worst case
     * (removal from the dispatch queue). Space: O(1).</p>
     *
     * @param confirmed whether the operator confirmed the assignment
     * @return true if the assignment was applied, false if the operator did not confirm
     * @throws VehicleNotFoundException          if the vehicle does not exist
     * @throws IncidentNotFoundException         if the incident does not exist
     * @throws InvalidAssignmentException        if the incident is resolved, in progress or already has a vehicle
     * @throws VehicleNotAvailableException      if the vehicle is not AVAILABLE
     * @throws IncompatibleVehicleTypeException  if the vehicle type cannot attend the incident type
     */
    public boolean assignVehicle(String vehicleId, String incidentId, boolean confirmed)
            throws VehicleNotFoundException, IncidentNotFoundException, InvalidAssignmentException,
            VehicleNotAvailableException, IncompatibleVehicleTypeException {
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
            throw new IncompatibleVehicleTypeException("Un vehículo de tipo " + vehicle.getType()
                    + " no puede atender un incidente de tipo " + incident.getType() + ".");
        }
        if (!confirmed) {
            return false;
        }

        incidents.updateIncident(incidentId, null, vehicleId, null);
        try {
            vehicles.changeVehicleStatus(vehicleId, VehicleStatus.EN_ROUTE, incidentId);
        } catch (RuntimeException e) {
            incidents.rollbackAssignment(incident); // undo, so both entities stay consistent
            throw e;
        }
        pushAction(ActionType.ASSIGN_VEHICLE, incidentId, vehicleId);
        publish(EventType.VEHICLE_ASSIGNED, vehicleId + " -> " + incidentId);
        return true;
    }

    /**
     * "Attend next" button: takes the incident with the highest priority (top of the heap, O(1)),
     * proposes the best vehicle and assigns it.
     * <p>Time: O(v log v) for the suggestion + the assignment cost. Space: O(v).</p>
     *
     * @return the attended incident
     * @throws EmptyStructureException    if there are no active incidents
     * @throws InvalidAssignmentException if the most urgent incident is already being attended or
     *                                    no available vehicle can attend it
     */
    public Incident attendNext() throws EmptyStructureException, InvalidAssignmentException {
        Incident next = incidents.selectNextIncident();
        if (next.getAssignedVehicleId() != null) {
            throw new InvalidAssignmentException("El incidente más prioritario (" + next.getId()
                    + ") ya está siendo atendido por " + next.getAssignedVehicleId() + ".");
        }
        Vehicle candidate = suggestVehicle(next.getId());
        if (candidate == null) {
            throw new InvalidAssignmentException("No hay un vehículo disponible y compatible para atender "
                    + next.getId() + " (" + next.getType() + ").");
        }
        assignVehicle(candidate.getId(), next.getId(), true);
        return next;
    }

    // ================================================================ attention (RF-8)

    /**
     * Starts the attention: the vehicle arrives (EN_ROUTE to ATTENDING) and the incident goes
     * from PENDING to IN_PROGRESS.
     * <p>Time: O(1) average (hash lookups) + O(1) updates. Space: O(1).</p>
     *
     * @throws IncidentNotFoundException        if the incident does not exist
     * @throws InvalidStatusTransitionException if it has no vehicle or is not PENDING
     */
    public void startAttention(String incidentId)
            throws IncidentNotFoundException, InvalidStatusTransitionException {
        Incident incident = incidents.findIncidentById(incidentId);
        String vehicleId = incident.getAssignedVehicleId();
        if (vehicleId == null) {
            throw new InvalidStatusTransitionException("El incidente " + incidentId + " no tiene vehículo asignado.");
        }
        if (incident.getStatus() != IncidentStatus.PENDING) {
            throw new InvalidStatusTransitionException("El incidente " + incidentId + " no está PENDIENTE.");
        }
        vehicles.changeVehicleStatus(vehicleId, VehicleStatus.ATTENDING, incidentId);
        incidents.updateIncident(incidentId, IncidentStatus.IN_PROGRESS, null, null);
        pushAction(ActionType.START_ATTENTION, incidentId, vehicleId);
        publish(EventType.VEHICLE_STATUS_CHANGED, vehicleId + " -> " + VehicleStatus.ATTENDING);
    }

    /**
     * Resolves an incident IN_PROGRESS at the current simulation second: the incident leaves the active
     * structures (BST, heap) but stays in the hash table, and the vehicle becomes AVAILABLE again.
     * <p>Time: O(log n) average when it is the most urgent incident (extractMax), O(n) otherwise
     * (arbitrary removal from the heap). Space: O(h) for the BST recursion.</p>
     *
     * @return the resolved incident
     * @throws IncidentNotFoundException        if the incident does not exist
     * @throws InvalidStatusTransitionException if it is not IN_PROGRESS
     */
    public Incident resolveIncident(String incidentId)
            throws IncidentNotFoundException, InvalidStatusTransitionException {
        Incident incident = incidents.findIncidentById(incidentId);
        if (incident.getStatus() != IncidentStatus.IN_PROGRESS) {
            throw new InvalidStatusTransitionException("Solo se puede resolver un incidente EN PROCESO; "
                    + incidentId + " está " + incident.getStatus() + ".");
        }
        String vehicleId = incident.getAssignedVehicleId();
        incidents.updateIncident(incidentId, IncidentStatus.RESOLVED, null, incidents.getClock().getSeconds());
        vehicles.changeVehicleStatus(vehicleId, VehicleStatus.AVAILABLE, null);
        pushAction(ActionType.RESOLVE_INCIDENT, incidentId, vehicleId);
        publish(EventType.VEHICLE_STATUS_CHANGED, vehicleId + " -> " + VehicleStatus.AVAILABLE);
        if (resolutionListener != null) {
            resolutionListener.incidentResolved(incident);
        }
        return incident;
    }

    // ================================================================ last action (CyED RF22)

    /**
     * Returns the last management action of the operator (peek on the stack), to show it as
     * "last action" in the Incident Panel.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @return the last action, or null if the operator has not done any action yet
     */
    public OperatorAction getLastAction() {
        return actionHistory.isEmpty() ? null : actionHistory.peek();
    }

    /** @return number of actions done by the operator. Time O(1). */
    public int getActionCount() {
        return actionHistory.size();
    }
}