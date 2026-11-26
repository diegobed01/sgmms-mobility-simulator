package model;

import exceptions.EmptyStructureException;
import exceptions.IncidentNotFoundException;
import exceptions.IncompatibleVehicleTypeException;
import exceptions.InvalidAssignmentException;
import exceptions.InvalidStatusTransitionException;
import exceptions.VehicleNotAvailableException;
import exceptions.VehicleNotFoundException;
import model.structures.HashTable;
import model.structures.LinkedList;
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
 * <p>With a road network connected ({@link #setRoadNetwork}) the dispatch uses the city graph:
 * the suggestion picks the vehicle with the smallest Floyd-Warshall distance (CyED RF33) and every
 * assignment plans the Dijkstra route of the vehicle and records it in a {@link DispatchRecord}
 * (CyED RF32), used later by the score (CyED RF35).</p>
 */
public class DispatchManager {

    private final IncidentManager incidents;
    private final VehicleManager vehicles;
    private final Stack<OperatorAction> actionHistory = new Stack<>();
    private SimulationEventQueue eventQueue;
    private ResolutionListener resolutionListener;
    private RoadNetworkAnalyzer network;
    private ResponseTimeMatrix responseMatrix;
    private final HashTable<String, DispatchRecord> dispatches = new HashTable<>();
    /** Vehicles that crashed (RF-4): vehicle ID -> ID of the accident they wait for. They cannot move. */
    private final HashTable<String, String> crashed = new HashTable<>();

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
     * the Floyd-Warshall response matrix built on it. With null the dispatch works without the graph
     * (Manhattan distance, no route).
     */
    public void setRoadNetwork(RoadNetworkAnalyzer network) {
        this.network = network;
        this.responseMatrix = network == null ? null : new ResponseTimeMatrix(network);
    }

    /** @return the response matrix built from the road network, or null without network. */
    public ResponseTimeMatrix getResponseMatrix() {
        return responseMatrix;
    }

    /**
     * Routing record of the dispatch of an incident (kept after the incident is resolved, so the score
     * can use it).
     * <p>Time: O(1) average. Space: O(1).</p>
     *
     * @return the record, or null if the incident was dispatched without a road network or not at all
     */
    public DispatchRecord getDispatchRecord(String incidentId) {
        return incidentId == null ? null : dispatches.get(incidentId);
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

    // ================================================================ crashed vehicles (RF-4)

    /**
     * A vehicle that caused a collision stays where it crashed until the accident is resolved: it is not
     * suggested, it cannot be assigned and it does not advance on its route. Time O(1) average. Space O(1).
     */
    public void immobilize(String vehicleId, String accidentId) {
        if (vehicleId != null && accidentId != null) {
            crashed.put(vehicleId, accidentId);
        }
    }

    /** @return the accident the vehicle is waiting for, or null if it can move. Time O(1) average. */
    public String getBlockingAccident(String vehicleId) {
        return vehicleId == null ? null : crashed.get(vehicleId);
    }

    /** @return whether the vehicle crashed and waits for its accident to be resolved. Time O(1) average. */
    public boolean isImmobilized(String vehicleId) {
        return getBlockingAccident(vehicleId) != null;
    }

    /**
     * A crashed vehicle never attends its own accident: another vehicle of the right type has to come.
     * The only exception avoids a game that can never go on: when EVERY vehicle that could attend the accident
     * crashed (for example the two ambulances crashed into each other), one of the crashed ones standing on
     * the accident attends it there, without moving.
     * <p>Time: O(v) for v vehicles. Space: O(1).</p>
     */
    private boolean isLastResort(Vehicle vehicle, Incident incident) {
        String accident = getBlockingAccident(vehicle.getId());
        if (accident == null || !accident.equals(incident.getId())
                || !vehicle.getPosition().equals(incident.getLocation())
                || (vehicle.getStatus() != VehicleStatus.AVAILABLE && vehicle.getStatus() != VehicleStatus.EN_ROUTE)) {
            return false;
        }
        for (Vehicle other : vehicles.getAllVehicles()) {
            if (VehicleCompatibility.isCompatible(other.getType(), incident.getType()) && !isImmobilized(other.getId())
                    && other.getStatus() != VehicleStatus.OUT_OF_SERVICE) {
                return false; // that one can come, even if it has to finish another call first
            }
        }
        return true;
    }

    /**
     * The crashed vehicle was going to another incident and has to stay at the accident: that incident goes
     * back to the dispatch queue without a vehicle, so the operator can send another one.
     * Time O(n) for the dispatch queue. Space O(1).
     */
    private void abandonMission(Vehicle vehicle) {
        Incident previous = incidents.findIncidentById(vehicle.getAssignedIncidentId());
        incidents.rollbackAssignment(previous);
        dispatches.remove(previous.getId());
        vehicle.setStatus(VehicleStatus.AVAILABLE);
        vehicle.setAssignedIncidentId(null);
        vehicle.setPlannedRoute(null);
        publish(EventType.VEHICLE_STATUS_CHANGED, vehicle.getId() + " deja " + previous.getId()
                + " para atender el choque donde está");
    }

    /**
     * Frees the vehicles that were waiting for this accident.
     * <p>Time: O(v) for v crashed vehicles. Space: O(v).</p>
     *
     * @return IDs of the freed vehicles (empty if none)
     */
    public LinkedList<String> release(String accidentId) {
        LinkedList<String> freed = new LinkedList<>();
        for (String vehicleId : crashed.keys()) {
            if (crashed.get(vehicleId).equals(accidentId)) {
                freed.addLast(vehicleId);
            }
        }
        for (String vehicleId : freed) {
            crashed.remove(vehicleId);
        }
        return freed;
    }

    // ================================================================ suggestion (RF-7, CyED RF28)

    /**
     * Proposes the most suitable vehicle for an incident. It is only a suggestion: nothing changes.
     * The AVAILABLE and compatible vehicles are inserted in a priority queue ordered by
     * {@link VehicleCandidateOrder}. Without road network: natural type first (ambulance for an accident
     * before a patrol), then the closest one (Manhattan distance), then the smallest ID. With road network
     * (CyED RF33): the smallest precomputed Floyd-Warshall distance first, then type, then ID; vehicles
     * that cannot reach the incident are left out. The candidate is the top of the heap.
     * <p>Time: best O(1) (the incident is not PENDING or already has a vehicle: it returns at once);
     * average O(v log v) with v registered vehicles (v insertions in the heap, each comparison O(1) with
     * the matrix) + O(1) peek; worst O(v log v + V³) when the network changed since the last matrix and
     * Floyd-Warshall runs again. Space: O(v) for the heap.</p>
     *
     * @return the candidate, or null if there is none (or the incident is no longer PENDING without a vehicle)
     * @throws IncidentNotFoundException if the incident does not exist
     */
    public Vehicle suggestVehicle(String incidentId) throws IncidentNotFoundException {
        Incident incident = incidents.findIncidentById(incidentId);
        if (incident.getStatus() != IncidentStatus.PENDING || incident.getAssignedVehicleId() != null) {
            return null;
        }
        PriorityQueue<Vehicle> candidates = new PriorityQueue<>(new VehicleCandidateOrder(incident, responseMatrix));
        for (Vehicle vehicle : vehicles.getAllVehicles()) {
            if (isCandidate(vehicle, incident) && reaches(vehicle, incident)) {
                candidates.insert(vehicle);
            }
        }
        return candidates.isEmpty() ? null : candidates.peekMax();
    }

    private boolean isCandidate(Vehicle vehicle, Incident incident) {
        if (!VehicleCompatibility.isCompatible(vehicle.getType(), incident.getType())) {
            return false;
        }
        return (vehicle.getStatus() == VehicleStatus.AVAILABLE && !isImmobilized(vehicle.getId()))
                || isLastResort(vehicle, incident);
    }

    /** @return true without network, or if the matrix has a finite distance. Time O(1). */
    private boolean reaches(Vehicle vehicle, Incident incident) {
        return responseMatrix == null
                || !Double.isInfinite(responseMatrix.getDistance(vehicle.getPosition(), incident.getLocation()));
    }

    /**
     * Optimum of an incident (CyED RF35): minimum Floyd-Warshall distance among the AVAILABLE and
     * compatible vehicles. Time O(v) with the matrix up to date.
     */
    private double optimalCost(Incident incident) {
        double best = Double.POSITIVE_INFINITY;
        for (Vehicle vehicle : vehicles.getAllVehicles()) {
            if (isCandidate(vehicle, incident)) {
                best = Math.min(best, responseMatrix.getDistance(vehicle.getPosition(), incident.getLocation()));
            }
        }
        return best;
    }

    // ================================================================ assignment (RF-7)

    /**
     * Assigns an AVAILABLE and compatible vehicle to a PENDING incident that has no vehicle yet.
     * The data is validated first (so an invalid pair is always reported) and then, only if the operator
     * confirmed, the vehicle goes EN_ROUTE and the incident records it (and leaves the dispatch queue).
     * The incident stays PENDING until startAttention. Nothing changes if anything is rejected.
     * <p>With road network (CyED RF32) the least-cost route from the vehicle to the incident is computed
     * with Dijkstra (congested weights, custom min-heap); it becomes the planned route of the vehicle and
     * is recorded with its cost and the Floyd-Warshall optimum in a {@link DispatchRecord}.</p>
     * <p>Time: O(1) average (two hash lookups) plus the update of the incident, O(n) worst case
     * (removal from the dispatch queue); with network + O((V + E) log V) for Dijkstra and O(v) for the
     * optimum. Space: O(1), O(V) with network.</p>
     *
     * @param confirmed whether the operator confirmed the assignment
     * @return true if the assignment was applied, false if the operator did not confirm
     * @throws VehicleNotFoundException          if the vehicle does not exist
     * @throws IncidentNotFoundException         if the incident does not exist
     * @throws InvalidAssignmentException        if the incident is resolved, in progress or already has a vehicle
     * @throws VehicleNotAvailableException      if the vehicle is not AVAILABLE (a crashed vehicle can only attend
     *                                           its own accident when no other one can, see isLastResort)
     * @throws IncompatibleVehicleTypeException  if the vehicle type cannot attend the incident type
     * @throws InvalidAssignmentException        also if, with road network, no route joins the vehicle and the incident,
     *                                           or if the vehicle crashed and its accident is not resolved yet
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
        boolean lastResort = VehicleCompatibility.isCompatible(vehicle.getType(), incident.getType())
                && isLastResort(vehicle, incident);
        if (vehicle.getStatus() != VehicleStatus.AVAILABLE && !lastResort) {
            throw new VehicleNotAvailableException(vehicleId);
        }
        if (isImmobilized(vehicleId) && !lastResort) {
            throw new InvalidAssignmentException("El vehículo " + vehicleId + " chocó y no se puede mover hasta que"
                    + " se resuelva el accidente " + getBlockingAccident(vehicleId) + ".");
        }
        if (!VehicleCompatibility.isCompatible(vehicle.getType(), incident.getType())) {
            throw new IncompatibleVehicleTypeException("Un vehículo de tipo " + vehicle.getType()
                    + " no puede atender un incidente de tipo " + incident.getType() + ".");
        }
        LeastCostRoute route = null;
        if (network != null) {
            route = network.findLeastCostRoute(vehicle.getPosition(), incident.getLocation());
            if (!route.isReachable()) {
                throw new InvalidAssignmentException("No hay una ruta transitable entre " + vehicleId + " "
                        + vehicle.getPosition() + " y el incidente " + incidentId + " " + incident.getLocation() + ".");
            }
        }
        if (!confirmed) {
            return false;
        }
        if (lastResort && vehicle.getStatus() == VehicleStatus.EN_ROUTE) {
            abandonMission(vehicle);
        }
        DispatchRecord record = null;
        if (route != null) {
            record = new DispatchRecord(incidentId, vehicleId, route.getRoute(), route.getCost(),
                    Math.min(route.getCost(), optimalCost(incident)), incident.getGenerationTime(),
                    incidents.getClock().getSeconds());
        }

        incidents.updateIncident(incidentId, null, vehicleId, null);
        try {
            vehicles.changeVehicleStatus(vehicleId, VehicleStatus.EN_ROUTE, incidentId);
        } catch (RuntimeException e) {
            incidents.rollbackAssignment(incident); // undo, so both entities stay consistent
            throw e;
        }
        if (record != null) {
            vehicle.setPlannedRoute(record.getRoute());
            dispatches.put(incidentId, record);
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
     * <p>Time: best O(log n) when it is the most urgent incident (extractMax of the heap); average
     * O(log n) for the BST removal plus the heap removal; worst O(n) when it must be removed from an
     * arbitrary position of the heap (or the BST is degenerate). Space: O(h) for the BST recursion.</p>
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