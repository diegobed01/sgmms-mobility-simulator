package model;

/**
 * Lets the IncidentManager ask whether a vehicle exists without depending on the VehicleManager (RF-6).
 * The VehicleManager will implement it; tests use a lambda.
 */
public interface VehicleLookup {
    boolean existsVehicle(String vehicleId);
}
