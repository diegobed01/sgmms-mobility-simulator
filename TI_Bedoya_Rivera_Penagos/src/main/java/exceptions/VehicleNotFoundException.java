package exceptions;

public class VehicleNotFoundException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public VehicleNotFoundException(String vehicleId) {
        super("Vehicle not found: " + vehicleId);
    }
}