package model;

import exceptions.IncidentNotFoundException;
import exceptions.InvalidIncidentException;
import exceptions.InvalidStatusTransitionException;
import exceptions.VehicleNotFoundException;
import model.structures.BinarySearchTree;
import model.structures.HashTable;
import model.structures.LinkedList;

import java.time.LocalDateTime;

/**
 * Registers, queries and updates the incidents (RF-3) and answers priority queries (RF-5).
 * It keeps three structures consistent with each other:
 * <ul>
 *   <li>a binary search tree with the ACTIVE incidents (PENDING or IN_PROGRESS), ordered by priority;</li>
 *   <li>a priority queue (heap) with the same active incidents, to read the most urgent one in O(1);</li>
 *   <li>a hash table with EVERY incident (also the resolved ones) to find it by ID in O(1) on average.</li>
 * </ul>
 * updateIncident validates every transition rule by itself (N7).
 */
public class IncidentManager {

    private final CityMap map;
    private final SimulationClock clock;
    private final VehicleLookup vehicleLookup;
    private final BinarySearchTree<Incident> activeTree = new BinarySearchTree<>(new IncidentPriorityOrder());
    private final HashTable<String, Incident> incidentsById = new HashTable<>();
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

    /**
     * Registers a new incident with a unique ID, state PENDING, no vehicle and no resolution time.
     * generationTime is the clock value at that moment. Nothing is inserted if the data is invalid.
     * <p>Time: best O(1), average O(log n), worst O(n) (tree insertion; the hash insertion is O(1) amortized).
     * Space: O(1) extra.</p>
     *
     * @throws InvalidIncidentException if a field is null/blank or the location is outside the map or on an obstacle
     */
    public Incident registerIncident(IncidentType type, Position location, Severity severity, String description)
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
        incidentsById.put(id, incident);
        return incident;
    }

    /**
     * Finds an incident (active or resolved) by its ID.
     * <p>Time: best O(1), average O(1), worst O(n) (hash table with chaining). Space: O(1).</p>
     *
     * @throws IncidentNotFoundException if the ID is null, empty or does not exist
     */
    public Incident findIncidentById(String id) throws IncidentNotFoundException {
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
    public Incident updateIncident(String id, IncidentStatus newStatus, String vehicleId, Integer resolutionTime)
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

        incident.setAssignedVehicleId(vehicleAfterUpdate);
        if (changesStatus) {
            incident.setStatus(newStatus);
            if (newStatus == IncidentStatus.RESOLVED) {
                incident.setResolutionTime(resolutionTime);
                activeTree.remove(incident);
            }
        }
        return incident;
    }

    /**
     * Returns the active incidents (PENDING or IN_PROGRESS) from the highest to the lowest priority.
     * Never returns null.
     * <p>Time: O(n) in every case. Space: O(n).</p>
     */
    public LinkedList<Incident> getActiveIncidents() {
        return activeTree.toListDescending();
    }

}
