package model;

import exceptions.IncidentNotFoundException;
import exceptions.InvalidStatusTransitionException;
import exceptions.InvalidVehicleException;
import exceptions.VehicleNotFoundException;
import model.structures.HashTable;
import model.structures.LinkedList;

/**
 * Registers and queries the attention vehicles (RF-6) and controls their life cycle:
 * AVAILABLE -> EN_ROUTE -> ATTENDING -> AVAILABLE, plus AVAILABLE <-> OUT_OF_SERVICE.
 * Vehicles are stored in a hash table keyed by ID. It implements {@link VehicleLookup} so the
 * IncidentManager can check that a vehicle exists.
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
    public Vehicle registerVehicle(String id, VehicleType type, Position location) throws InvalidVehicleException {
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
     * Finds a vehicle by ID.
     * <p>Time: best O(1), average O(1), worst O(n). Space: O(1).</p>
     *
     * @throws VehicleNotFoundException if the ID is null, empty or does not exist
     */
    public Vehicle findVehicleById(String id) throws VehicleNotFoundException {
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
    public LinkedList<Vehicle> getAllVehicles() {
        return vehicles.values();
    }

    @Override
    public boolean existsVehicle(String vehicleId) {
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
                IncidentStatus status = incidentLookup.statusOf(incidentId);
                if (status == null) {
                    throw new IncidentNotFoundException(incidentId);
                }
                if (status == IncidentStatus.RESOLVED) {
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
}
