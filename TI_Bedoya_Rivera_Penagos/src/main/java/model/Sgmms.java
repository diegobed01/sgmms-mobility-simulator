package model;

import exceptions.IncompatibleVehicleTypeException;
import exceptions.IncidentNotFoundException;
import exceptions.InvalidIncidentException;
import exceptions.InvalidStatusTransitionException;
import exceptions.InvalidVehicleException;
import exceptions.VehicleNotFoundException;
import model.structures.BinarySearchTree;
import model.structures.HashTable;
import model.structures.LinkedList;

import java.time.LocalDateTime;

/**
 * Application facade for RF1: register, query, list and update incidents.
 * Vehicles are registered here only as support for assignment cases RF1-14 and RF1-15.
 */
public class Sgmms {

    private final CityMap cityMap;
    private final HashTable<String, Incident> incidents = new HashTable<>();
    private final HashTable<String, Vehicle> vehicles = new HashTable<>();
    private int incidentSequence = 1;
    private int vehicleSequence = 1;

    public Sgmms() {
        this(new CityMap());
    }

    public Sgmms(CityMap cityMap) {
        this.cityMap = cityMap;
    }

    public Incident registerIncident(IncidentType type, int x, int y, Severity severity, String description) {
        if (type == null) {
            throw new InvalidIncidentException("The incident type is required");
        }
        if (severity == null) {
            throw new InvalidIncidentException("The incident severity is required");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new InvalidIncidentException("The incident description must not be empty");
        }
        if (!cityMap.isInside(x, y)) {
            throw new InvalidIncidentException("The incident position is outside the map limits");
        }

        String id = String.format("INC-%04d", incidentSequence++);
        Incident incident = new Incident(id, type, x, y, severity, description, LocalDateTime.now());
        incidents.put(id, incident);
        return incident;
    }

    public LinkedList<Incident> getActiveIncidents() {
        BinarySearchTree<Incident> ordered = new BinarySearchTree<>(new IncidentComparator());
        for (Incident incident : incidents.values()) {
            if (incident.getStatus() != IncidentStatus.RESOLVED) {
                ordered.insert(incident);
            }
        }
        return ordered.toListDescending();
    }

    public Incident findIncident(String incidentId) {
        Incident incident = incidents.get(incidentId);
        if (incident == null) {
            throw new IncidentNotFoundException(incidentId);
        }
        return incident;
    }

    public Incident updateIncident(String incidentId, IncidentStatus newStatus, String vehicleId,
                                   LocalDateTime resolutionTime) {
        Incident incident = findIncident(incidentId);

        if (vehicleId != null) {
            assignVehicle(incident, vehicleId);
        }

        if (newStatus != null) {
            applyStatusTransition(incident, newStatus, resolutionTime);
        }

        return incident;
    }

    public Vehicle registerVehicle(VehicleType type, int x, int y) {
        if (type == null) {
            throw new InvalidVehicleException("The vehicle type is required");
        }
        if (!cityMap.isInside(x, y)) {
            throw new InvalidVehicleException("The vehicle position is outside the map limits");
        }
        String id = String.format("VEH-%04d", vehicleSequence++);
        Vehicle vehicle = new Vehicle(id, type, x, y);
        vehicles.put(id, vehicle);
        return vehicle;
    }

    public Vehicle findVehicle(String vehicleId) {
        Vehicle vehicle = vehicles.get(vehicleId);
        if (vehicle == null) {
            throw new VehicleNotFoundException(vehicleId);
        }
        return vehicle;
    }

    public LinkedList<Vehicle> getAllVehicles() {
        return vehicles.values();
    }

    public boolean isCompatible(VehicleType vehicleType, IncidentType incidentType) {
        if (vehicleType == VehicleType.AMBULANCE) {
            return incidentType == IncidentType.ACCIDENT;
        }
        if (vehicleType == VehicleType.FIRE_TRUCK) {
            return incidentType == IncidentType.FIRE;
        }
        if (vehicleType == VehicleType.PATROL_CAR) {
            return incidentType == IncidentType.THEFT || incidentType == IncidentType.ACCIDENT;
        }
        return false;
    }

    private void assignVehicle(Incident incident, String vehicleId) {
        Vehicle vehicle = findVehicle(vehicleId);
        if (!isCompatible(vehicle.getType(), incident.getType())) {
            throw new IncompatibleVehicleTypeException(
                    "A " + vehicle.getType() + " cannot attend a " + incident.getType());
        }
        incident.setAssignedVehicleId(vehicle.getId());
        incident.setStatus(IncidentStatus.IN_PROGRESS);
        vehicle.setAssignedIncidentId(incident.getId());
        vehicle.setStatus(VehicleStatus.EN_ROUTE);
    }

    private void applyStatusTransition(Incident incident, IncidentStatus newStatus, LocalDateTime resolutionTime) {
        IncidentStatus current = incident.getStatus();
        if (current == newStatus) {
            return;
        }
        boolean allowed = (current == IncidentStatus.PENDING && newStatus == IncidentStatus.IN_PROGRESS)
                || (current == IncidentStatus.IN_PROGRESS && newStatus == IncidentStatus.RESOLVED);
        if (!allowed) {
            throw new InvalidStatusTransitionException(
                    "Incident " + incident.getId() + " cannot change from " + current + " to " + newStatus);
        }
        incident.setStatus(newStatus);
        if (newStatus == IncidentStatus.RESOLVED) {
            incident.setResolvedAt(resolutionTime != null ? resolutionTime : LocalDateTime.now());
        }
    }
}
