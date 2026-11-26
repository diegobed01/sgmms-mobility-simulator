package model;

import exceptions.IncidentNotFoundException;
import exceptions.InvalidStatusTransitionException;
import exceptions.InvalidVehicleException;
import exceptions.VehicleNotFoundException;
import model.structures.HashTable;
import model.structures.LinkedList;

/**
 * Registers and queries the attention vehicles (RF-6) and controls their life cycle:
 * AVAILABLE -&gt; EN_ROUTE -&gt; ATTENDING -&gt; AVAILABLE, plus AVAILABLE &lt;-&gt; OUT_OF_SERVICE.
 * Vehicles are stored in a hash table keyed by ID. It implements {@link VehicleLookup} so the
 * IncidentManager can check that a vehicle exists.
 * <p>
 * Concurrency: the vehicles are a shared resource between the simulation threads (dispatch, movement)
 * and the "Vehículos" screen, so the public methods are {@code synchronized}. The only call to another
 * manager (the incident status in {@link #changeVehicleStatus}) is made outside the lock to avoid a
 * deadlock with IncidentManager.
 * </p>
 */
public class VehicleManager implements VehicleLookup {

    private final CityMap map;
    private final IncidentLookup incidentLookup;
    private final HashTable<String, Vehicle> vehicles = new HashTable<>();

    /** Manager without a map: locations are not validated. */
    public VehicleManager() {
        this(null, null);
    }

    /** Manager associated with a map: locations must be inside it and walkable. */
    public VehicleManager(CityMap map) {
        this(map, null);
    }

    /**
     * @param incidentLookup used to check the incident of an EN_ROUTE vehicle; if null that check is skipped
     */
    public VehicleManager(CityMap map, IncidentLookup incidentLookup) {
        this.map = map;
        this.incidentLookup = incidentLookup;
    }

    /**
     * Registers a vehicle AVAILABLE and without incident.
     * <p>Time: best O(1), average O(1), worst O(n) (hash table with chaining). Space: O(1).</p>
     *
     * @throws InvalidVehicleException if the ID is null/empty or repeated, the type is null,
     *                                 or the location is outside the map or on an obstacle
     */
    public synchronized Vehicle registerVehicle(String id, VehicleType type, Position location) throws InvalidVehicleException {
        if (id == null || id.trim().isEmpty()) {
            throw new InvalidVehicleException("El ID del vehículo no puede ser nulo ni vacío.");
        }
        if (type == null) {
            throw new InvalidVehicleException("El tipo de vehículo no puede ser nulo.");
        }
        if (location == null) {
            throw new InvalidVehicleException("La ubicación del vehículo no puede ser nula.");
        }
        if (map != null && !map.isWalkable(location)) {
            throw new InvalidVehicleException("La ubicación " + location
                    + " está fuera del mapa o es una zona restringida (obstáculo).");
        }
        if (vehicles.containsKey(id)) {
            throw new InvalidVehicleException("Ya existe un vehículo con el ID: " + id);
        }
        Vehicle vehicle = new Vehicle(id, type, location);
        vehicles.put(id, vehicle);
        return vehicle;
    }

    /**
     * Puts back a vehicle recovered from a saved simulation (RF-16) with its position, state, incident
     * and planned route. If a vehicle with the same ID exists (the one of the JSON file), it is replaced.
     * <p>Time: O(1) average. Space: O(1).</p>
     *
     * @throws InvalidVehicleException if the vehicle or its ID is null
     */
    public synchronized void restoreVehicle(Vehicle vehicle) throws InvalidVehicleException {
        if (vehicle == null || vehicle.getId() == null) {
            throw new InvalidVehicleException("No se puede recuperar un vehículo nulo o sin ID.");
        }
        vehicles.put(vehicle.getId(), vehicle);
    }

    /**
     * Finds a vehicle by ID.
     * <p>Time: best O(1), average O(1), worst O(n). Space: O(1).</p>
     *
     * @throws VehicleNotFoundException if the ID is null, empty or does not exist
     */
    public synchronized Vehicle findVehicleById(String id) throws VehicleNotFoundException {
        if (id == null || id.isEmpty()) {
            throw new VehicleNotFoundException(id);
        }
        Vehicle vehicle = vehicles.get(id);
        if (vehicle == null) {
            throw new VehicleNotFoundException(id);
        }
        return vehicle;
    }

    /**
     * Returns every registered vehicle (in no particular order). Never returns null.
     * <p>Time: O(n + m) with m buckets. Space: O(n).</p>
     */
    public synchronized LinkedList<Vehicle> getAllVehicles() {
        return vehicles.values();
    }

    @Override
    public synchronized boolean existsVehicle(String vehicleId) {
        return vehicleId != null && !vehicleId.isEmpty() && vehicles.containsKey(vehicleId);
    }

    /**
     * Changes the state of a vehicle following its life cycle. Every check is done before
     * changing anything, so a rejected change leaves the vehicle untouched.
     * <ul>
     *   <li>AVAILABLE to EN_ROUTE: needs the ID of an existing active incident, which gets linked to the vehicle.</li>
     *   <li>EN_ROUTE to ATTENDING: the incident must be the linked one (or null).</li>
     *   <li>ATTENDING to AVAILABLE: releases the incident.</li>
     *   <li>AVAILABLE to OUT_OF_SERVICE and back to AVAILABLE.</li>
     * </ul>
     * <p>Time: best O(1), average O(1), worst O(n) (search by ID). Space: O(1).</p>
     *
     * @throws VehicleNotFoundException        if the vehicle does not exist
     * @throws IncidentNotFoundException       if the incident of an EN_ROUTE change does not exist
     * @throws InvalidStatusTransitionException if the transition is not allowed
     */
    public Vehicle changeVehicleStatus(String id, VehicleStatus newStatus, String incidentId)
            throws VehicleNotFoundException, IncidentNotFoundException, InvalidStatusTransitionException {
        // The incident is asked BEFORE taking this lock. IncidentManager calls existsVehicle() while it
        // holds its own lock, so taking both locks here in the opposite order could cause a deadlock.
        IncidentStatus incidentStatus = null;
        if (newStatus == VehicleStatus.EN_ROUTE && incidentLookup != null
                && incidentId != null && !incidentId.isEmpty()) {
            incidentStatus = incidentLookup.statusOf(incidentId);
        }
        synchronized (this) {
            return applyStatusChange(id, newStatus, incidentId, incidentStatus);
        }
    }

    /** Body of {@link #changeVehicleStatus}; it always runs while holding the lock of this manager. */
    private Vehicle applyStatusChange(String id, VehicleStatus newStatus, String incidentId,
                                     IncidentStatus incidentStatus)
            throws VehicleNotFoundException, IncidentNotFoundException, InvalidStatusTransitionException {
        Vehicle vehicle = findVehicleById(id);
        VehicleStatus current = vehicle.getStatus();
        if (newStatus == null) {
            throw new InvalidStatusTransitionException("El nuevo estado del vehículo no puede ser nulo.");
        }
        boolean allowed = (current == VehicleStatus.AVAILABLE
                && (newStatus == VehicleStatus.EN_ROUTE || newStatus == VehicleStatus.OUT_OF_SERVICE))
                || (current == VehicleStatus.EN_ROUTE && newStatus == VehicleStatus.ATTENDING)
                || (current == VehicleStatus.ATTENDING && newStatus == VehicleStatus.AVAILABLE)
                || (current == VehicleStatus.OUT_OF_SERVICE && newStatus == VehicleStatus.AVAILABLE);
        if (!allowed) {
            throw new InvalidStatusTransitionException("Transición no permitida para el vehículo " + id + ": "
                    + current + " -> " + newStatus + ".");
        }

        String incidentAfter = null;
        if (newStatus == VehicleStatus.EN_ROUTE) {
            if (incidentId == null || incidentId.isEmpty()) {
                throw new InvalidStatusTransitionException("Para enviar el vehículo " + id + " se requiere un incidente.");
            }
            if (incidentLookup != null) {
                if (incidentStatus == null) {
                    throw new IncidentNotFoundException(incidentId);
                }
                if (incidentStatus == IncidentStatus.RESOLVED) {
                    throw new InvalidStatusTransitionException("El incidente " + incidentId + " ya está resuelto.");
                }
            }
            incidentAfter = incidentId;
        } else if (newStatus == VehicleStatus.ATTENDING) {
            if (incidentId != null && !incidentId.equals(vehicle.getAssignedIncidentId())) {
                throw new InvalidStatusTransitionException("El vehículo " + id + " está asignado a "
                        + vehicle.getAssignedIncidentId() + ", no a " + incidentId + ".");
            }
            incidentAfter = vehicle.getAssignedIncidentId();
        }

        vehicle.setStatus(newStatus);
        vehicle.setAssignedIncidentId(incidentAfter);
        return vehicle;
    }

    /**
     * Query of the "Vehículos" screen: the vehicles of a type and/or a state, sorted by ID.
     * A null filter means "any". The result is a new list, so the caller can walk it while the
     * simulation threads keep changing the vehicles.
     * <p>Sorting: each vehicle is inserted in its place (insertion sort on the own linked list).
     * Time: O(n + m) to read the table plus O(k^2) to sort the k matching vehicles in the worst case,
     * fine for the dozens of vehicles of the city. Space: O(k).</p>
     *
     * @param type   type to keep, or null for every type
     * @param status state to keep, or null for every state
     */
    public synchronized LinkedList<Vehicle> findVehicles(VehicleType type, VehicleStatus status) {
        LinkedList<Vehicle> sorted = new LinkedList<>();
        for (Vehicle vehicle : vehicles.values()) {
            if ((type == null || vehicle.getType() == type) && (status == null || vehicle.getStatus() == status)) {
                insertSortedById(sorted, vehicle);
            }
        }
        return sorted;
    }

    /** Inserts the vehicle keeping the list ordered by ID. Time O(k). */
    private static void insertSortedById(LinkedList<Vehicle> sorted, Vehicle vehicle) {
        LinkedList<Vehicle> rebuilt = new LinkedList<>();
        boolean placed = false;
        while (!sorted.isEmpty()) {
            Vehicle current = sorted.removeFirst();
            if (!placed && vehicle.getId().compareTo(current.getId()) < 0) {
                rebuilt.addLast(vehicle);
                placed = true;
            }
            rebuilt.addLast(current);
        }
        if (!placed) {
            rebuilt.addLast(vehicle);
        }
        for (Vehicle v : rebuilt) {
            sorted.addLast(v);
        }
    }

    /** @return how many vehicles are in that state. Time O(n + m). */
    public synchronized int countByStatus(VehicleStatus status) {
        int count = 0;
        for (Vehicle vehicle : vehicles.values()) {
            if (vehicle.getStatus() == status) {
                count++;
            }
        }
        return count;
    }
}
