package exceptions;

/** Thrown when a vehicle ID does not correspond to any registered vehicle. */
public class VehicleNotFoundException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public VehicleNotFoundException(String vehicleId) {
        super("No se encontró ningún vehículo con el ID: " + vehicleId);
    }
}
