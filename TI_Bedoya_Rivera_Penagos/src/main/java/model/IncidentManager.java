package model;

import exceptions.EmptyStructureException;
import exceptions.IncidentNotFoundException;
import exceptions.InvalidIncidentException;
import exceptions.InvalidStatusTransitionException;
import exceptions.VehicleNotFoundException;
import model.structures.BinarySearchTree;
import model.structures.HashTable;
import model.structures.LinkedList;
import model.structures.PriorityQueue;
import model.structures.Queue;
import model.structures.TreeNodeInfo;

import java.time.LocalDateTime;

/**
 * Registers, queries and updates the incidents (RF-3) and answers priority queries (RF-5).
 * It keeps four structures consistent with each other:
 * <ul>
 *   <li>a binary search tree with the ACTIVE incidents (PENDING or IN_PROGRESS), ordered by priority
 *       (APO II): full ordered traversal;</li>
 *   <li>a priority queue (binary heap) with the same active incidents, to read the most urgent one in
 *       O(1) (CyED RF27);</li>
 *   <li>a FIFO dispatch queue with the incidents that still have NO vehicle, in arrival order
 *       (CyED RF23): "which one arrived first?";</li>
 *   <li>a hash table with EVERY incident (also the resolved ones) to find it by ID in O(1) on average
 *       (CyED RF26).</li>
 * </ul>
 * Every change validates first and only then touches the structures, so they are updated
 * atomically (all or nothing). updateIncident validates every transition rule by itself (N7).
 * Public methods are {@code synchronized}: the incidents are a shared resource between the
 * generator thread and the thread that resolves them (RF20).
 */
public class IncidentManager implements IncidentLookup {

    private final CityMap map;
    private final SimulationClock clock;
    private final VehicleLookup vehicleLookup;
    private final BinarySearchTree<Incident> activeTree = new BinarySearchTree<>(new IncidentPriorityOrder());
    private final PriorityQueue<Incident> attentionQueue = new PriorityQueue<>(new IncidentPriorityOrder());
    private final Queue<Incident> dispatchQueue = new Queue<>();
    private final HashTable<String, Incident> incidentsById = new HashTable<>();
    private SimulationEventQueue eventQueue;
    private int nextIdNumber = 1;

    /** Manager without a map (locations are not validated against any limits) and without vehicles. */
    public IncidentManager() {
        this(null, new SimulationClock(), null);
    }

    /** Manager associated with a map: locations must be inside the map and walkable. */
    public IncidentManager(CityMap map) {
        this(map, new SimulationClock(), null);
    }

    public IncidentManager(CityMap map, SimulationClock clock, VehicleLookup vehicleLookup) {
        this.map = map;
        this.clock = clock == null ? new SimulationClock() : clock;
        this.vehicleLookup = vehicleLookup;
    }

    public SimulationClock getClock() {
        return clock;
    }

    /** Connects the events queue (RF24). If it is null, no events are published. */
    public synchronized void setEventQueue(SimulationEventQueue eventQueue) {
        this.eventQueue = eventQueue;
    }

    private void publish(EventType type, String message) {
        if (eventQueue != null) {
            eventQueue.publish(type, message, clock.getSeconds());
        }
    }

    /**
     * Registers a new incident with a unique ID, state PENDING, no vehicle and no resolution time.
     * generationTime is the clock value at that moment. Nothing is inserted if the data is invalid.
     * The incident is inserted in the tree, the heap, the dispatch queue and the hash table.
     * <p>Time: best O(1), average O(log n), worst O(n): tree insertion O(h), heap insertion O(log n),
     * enqueue O(1) and hash insertion O(1) amortized. Space: O(1) extra.</p>
     *
     * @throws InvalidIncidentException if a field is null/blank or the location is outside the map or on an obstacle
     */
    public synchronized Incident registerIncident(IncidentType type, Position location, Severity severity, String description)
            throws InvalidIncidentException {
        if (type == null) {
            throw new InvalidIncidentException("El tipo de incidente no puede ser nulo.");
        }
        if (severity == null) {
            throw new InvalidIncidentException("La gravedad del incidente no puede ser nula.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new InvalidIncidentException("La descripción del incidente no puede estar vacía.");
        }
        if (location == null) {
            throw new InvalidIncidentException("La ubicación del incidente no puede ser nula.");
        }
        if (map != null) {
            if (!map.isInside(location)) {
                throw new InvalidIncidentException("La ubicación " + location + " está fuera de los límites del mapa.");
            }
            if (!map.isWalkable(location)) {
                throw new InvalidIncidentException("La ubicación " + location + " es una zona restringida (obstáculo).");
            }
        }
        String id = "INC-" + nextIdNumber++;
        Incident incident = new Incident(id, type, location, severity, description.trim(),
                clock.getSeconds(), LocalDateTime.now());
        activeTree.insert(incident);
        attentionQueue.insert(incident);
        dispatchQueue.enqueue(incident);
        incidentsById.put(id, incident);
        publish(EventType.INCIDENT_GENERATED, incident.toString());
        return incident;
    }

    /**
     * Puts back an incident recovered from a saved simulation (RF-16), with its ID, state, vehicle and
     * times. A PENDING incident without vehicle goes back to the dispatch queue; a resolved one is only
     * kept in the hash table. The ID counter moves past its number so new IDs are never repeated.
     * <p>Time: O(log n) average (tree and heap insertion). Space: O(1).</p>
     *
     * @throws InvalidIncidentException if the incident is null or its ID is already registered
     */
    public synchronized void restoreIncident(Incident incident) throws InvalidIncidentException {
        if (incident == null) {
            throw new InvalidIncidentException("No se puede recuperar un incidente nulo.");
        }
        if (incidentsById.containsKey(incident.getId())) {
            throw new InvalidIncidentException("El incidente " + incident.getId() + " ya está registrado.");
        }
        incidentsById.put(incident.getId(), incident);
        if (incident.getStatus() != IncidentStatus.RESOLVED) {
            activeTree.insert(incident);
            attentionQueue.insert(incident);
            if (incident.getStatus() == IncidentStatus.PENDING && incident.getAssignedVehicleId() == null) {
                dispatchQueue.enqueue(incident);
            }
        }
        try {
            int number = Integer.parseInt(incident.getId().substring(incident.getId().indexOf('-') + 1));
            nextIdNumber = Math.max(nextIdNumber, number + 1);
        } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
            // an ID without number does not move the counter
        }
    }

    /** @return the number that the next registered incident will use (INC-n). */
    public synchronized int getNextIdNumber() {
        return nextIdNumber;
    }

    /** Moves the ID counter forward (never back), to continue a saved simulation. */
    public synchronized void advanceNextIdNumber(int next) {
        nextIdNumber = Math.max(nextIdNumber, next);
    }

    /**
     * Finds an incident (active or resolved) by its ID.
     * <p>Time: best O(1), average O(1), worst O(n) (hash table with chaining). Space: O(1).</p>
     *
     * @throws IncidentNotFoundException if the ID is null, empty or does not exist
     */
    public synchronized Incident findIncidentById(String id) throws IncidentNotFoundException {
        if (id == null || id.isEmpty()) {
            throw new IncidentNotFoundException(id);
        }
        Incident incident = incidentsById.get(id);
        if (incident == null) {
            throw new IncidentNotFoundException(id);
        }
        return incident;
    }

    /**
     * Updates the state, the assigned vehicle and/or the resolution time of an incident.
     * Allowed transitions: PENDING -> IN_PROGRESS (only with an assigned vehicle) and
     * IN_PROGRESS -> RESOLVED (with a resolution time >= generationTime). Every check is made
     * BEFORE changing anything, so an invalid update leaves the incident untouched.
     * Resolving an incident removes it from the active structures but keeps it in the hash table.
     * <p>Time: best O(1), average O(log n) (tree removal), worst O(n) (the heap removal is O(n)). Space: O(h) recursion.</p>
     *
     * @param newStatus      new state, or null to keep the current one
     * @param vehicleId      vehicle to assign, or null to keep the current one
     * @param resolutionTime absolute resolution instant in seconds; only valid together with RESOLVED
     * @throws IncidentNotFoundException       if the incident does not exist
     * @throws VehicleNotFoundException        if the vehicle does not exist
     * @throws InvalidStatusTransitionException if the transition is not allowed
     * @throws InvalidIncidentException        if the resolution time is missing, inconsistent or misplaced
     */
    public synchronized Incident updateIncident(String id, IncidentStatus newStatus, String vehicleId, Integer resolutionTime)
            throws IncidentNotFoundException, VehicleNotFoundException, InvalidStatusTransitionException,
            InvalidIncidentException {
        Incident incident = findIncidentById(id);

        if (incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new InvalidStatusTransitionException("El incidente " + id + " ya está resuelto y no admite cambios.");
        }
        String vehicleAfterUpdate = incident.getAssignedVehicleId();
        if (vehicleId != null) {
            if (vehicleLookup == null || !vehicleLookup.existsVehicle(vehicleId)) {
                throw new VehicleNotFoundException(vehicleId);
            }
            vehicleAfterUpdate = vehicleId;
        }
        if (resolutionTime != null && newStatus != IncidentStatus.RESOLVED) {
            throw new InvalidIncidentException("El tiempo de resolución solo se define al pasar a RESOLVED.");
        }
        boolean changesStatus = newStatus != null && newStatus != incident.getStatus();
        if (changesStatus) {
            if (incident.getStatus() == IncidentStatus.PENDING && newStatus == IncidentStatus.IN_PROGRESS) {
                if (vehicleAfterUpdate == null) {
                    throw new InvalidStatusTransitionException(
                            "El incidente " + id + " no puede pasar a EN PROCESO sin un vehículo asignado.");
                }
            } else if (incident.getStatus() == IncidentStatus.IN_PROGRESS && newStatus == IncidentStatus.RESOLVED) {
                if (resolutionTime == null) {
                    throw new InvalidIncidentException("Para resolver el incidente " + id + " se requiere el tiempo de resolución.");
                }
                if (resolutionTime < incident.getGenerationTime()) {
                    throw new InvalidIncidentException("El tiempo de resolución (" + resolutionTime
                            + " s) no puede ser menor al de generación (" + incident.getGenerationTime() + " s).");
                }
            } else {
                throw new InvalidStatusTransitionException("Transición no permitida: "
                        + incident.getStatus() + " -> " + newStatus + ".");
            }
        }

        boolean getsFirstVehicle = incident.getAssignedVehicleId() == null && vehicleAfterUpdate != null;
        incident.setAssignedVehicleId(vehicleAfterUpdate);
        if (getsFirstVehicle) {
            dispatchQueue.remove(incident); // it no longer waits for a vehicle (RF23)
        }
        if (changesStatus) {
            // The resolution time is written before the status: a thread that reads the incidents
            // outside this lock (the statistics screen) never sees RESOLVED without its time.
            if (newStatus == IncidentStatus.RESOLVED) {
                incident.setResolutionTime(resolutionTime);
            }
            incident.setStatus(newStatus);
            if (newStatus == IncidentStatus.RESOLVED) {
                // Atomic removal from the active structures; the hash table keeps it (history).
                activeTree.remove(incident);
                removeFromAttentionQueue(incident);
                dispatchQueue.remove(incident);
                publish(EventType.INCIDENT_RESOLVED, id + " resuelto en " + resolutionTime + " s");
            }
        }
        return incident;
    }

    /**
     * Removes an incident from the heap. If it is the most urgent one (the usual case when the operator
     * attends incidents in order) it uses extractMax in O(log n); otherwise remove in O(n).
     */
    private void removeFromAttentionQueue(Incident incident) {
        if (!attentionQueue.isEmpty() && attentionQueue.peekMax() == incident) {
            attentionQueue.extractMax();
        } else {
            attentionQueue.remove(incident);
        }
    }

    /**
     * Undoes the vehicle link of an incident whose assignment could not be completed.
     * The incident goes back to the end of the dispatch queue. Package-private: only the DispatchManager uses it.
     */
    synchronized void rollbackAssignment(Incident incident) {
        incident.setAssignedVehicleId(null);
        dispatchQueue.remove(incident); // avoid a duplicate if it was still there
        dispatchQueue.enqueue(incident);
    }

    // ================================================================ priority (RF-5, RF27)

    /**
     * Returns the active incident with the highest priority without modifying any structure.
     * <p>Time: O(1) in every case: the maximum is always at the root of the heap. Space: O(1).</p>
     *
     * @throws EmptyStructureException if there are no active incidents
     */
    public synchronized Incident getHighestPriorityIncident() throws EmptyStructureException {
        if (attentionQueue.isEmpty()) {
            throw new EmptyStructureException("No hay incidentes activos.");
        }
        return attentionQueue.peekMax();
    }

    /**
     * Selects the next incident to attend: the one with the highest priority. It does not change its
     * state nor extract it from the structures (RF-5).
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @throws EmptyStructureException if there are no active incidents
     */
    public synchronized Incident selectNextIncident() throws EmptyStructureException {
        return getHighestPriorityIncident();
    }

    /**
     * Returns the active incidents from the highest to the lowest priority (reverse in-order of the BST).
     * <p>Time: O(n) in every case. Space: O(n).</p>
     *
     * @throws EmptyStructureException if there are no active incidents
     */
    public synchronized LinkedList<Incident> getIncidentsByPriority() throws EmptyStructureException {
        if (activeTree.isEmpty()) {
            throw new EmptyStructureException("No hay incidentes activos.");
        }
        return activeTree.toListDescending();
    }

    /**
     * Picture of the priority BST for the "Árbol binario" screen: one entry per active incident with
     * its column (in-order) and depth. It is taken inside the lock, so the generator and resolver threads
     * cannot change the tree while it is being read; the view only receives this copy (MVC).
     * <p>Time: O(n). Space: O(n).</p>
     *
     * @return the layout of the tree; an empty list when there are no active incidents
     */
    public synchronized LinkedList<TreeNodeInfo<Incident>> getPriorityTreeLayout() {
        return activeTree.layout();
    }

    /** @return number of levels of the priority BST (0 when empty). Time O(n). */
    public synchronized int getPriorityTreeHeight() {
        return activeTree.height();
    }

    // ================================================================ dispatch queue (RF23)

    /**
     * Returns the incident that arrived first among the ones still without a vehicle.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @return the front of the dispatch queue, or null if every incident has a vehicle
     */
    public synchronized Incident getNextInDispatchQueue() {
        return dispatchQueue.isEmpty() ? null : dispatchQueue.front();
    }

    /** @return how many incidents are waiting for a vehicle. Time O(1). */
    public synchronized int getDispatchQueueSize() {
        return dispatchQueue.size();
    }

    // ================================================================ indicators (RF13)

    /** @return number of active incidents. Time O(1). */
    public synchronized int getActiveIncidentCount() {
        return activeTree.size();
    }

    /** @return number of active incidents of one type. Time O(n). */
    public synchronized int getActiveIncidentCount(IncidentType type) {
        int count = 0;
        for (Incident incident : activeTree.toListDescending()) {
            if (incident.getType() == type) {
                count++;
            }
        }
        return count;
    }

    // ================================================================ consistency (CyED RT-10)

    /**
     * Checks that the structures are consistent with each other: every incident of the BST is in the
     * hash table (same object) and is active; the hash table has exactly as many active incidents as
     * the BST; and the heap holds the same number of incidents as the BST.
     * <p>Time: O(n + m). Space: O(n).</p>
     */
    public synchronized boolean isConsistent() {
        for (Incident incident : activeTree.toListDescending()) {
            if (incidentsById.get(incident.getId()) != incident || incident.getStatus() == IncidentStatus.RESOLVED) {
                return false;
            }
        }
        int activeInHash = 0;
        for (Incident incident : incidentsById.values()) {
            if (incident.getStatus() != IncidentStatus.RESOLVED) {
                activeInHash++;
            }
        }
        return activeInHash == activeTree.size() && attentionQueue.size() == activeTree.size();
    }

    @Override
    public synchronized IncidentStatus statusOf(String incidentId) {
        if (incidentId == null || incidentId.isEmpty()) {
            return null;
        }
        Incident incident = incidentsById.get(incidentId);
        return incident == null ? null : incident.getStatus();
    }

    /**
     * Returns the active incidents (PENDING or IN_PROGRESS) from the highest to the lowest priority.
     * Never returns null.
     * <p>Time: O(n) in every case. Space: O(n).</p>
     */
    public synchronized LinkedList<Incident> getActiveIncidents() {
        return activeTree.toListDescending();
    }

    /**
     * Returns every incident registered so far, active AND resolved, for the statistics screen.
     * The hash table keeps the resolved incidents as history, so they are read from it.
     * It runs inside the lock, so the copy is consistent even while the simulation threads work.
     * <p>Time: O(n + m) for n incidents and m buckets. Space: O(n).</p>
     */
    public synchronized LinkedList<Incident> getAllIncidents() {
        return incidentsById.values();
    }

}
