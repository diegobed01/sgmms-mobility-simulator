package exceptions;

/** Thrown when a vehicle that is not AVAILABLE is requested for an assignment. */
public class VehicleNotAvailableException extends RuntimeException {
    public VehicleNotAvailableException(String vehicleId) {
        super("El vehículo " + vehicleId + " no está disponible para ser asignado.");
    }
}
