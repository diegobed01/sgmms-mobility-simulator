package exceptions;

public class VehicleNotAvailableException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public VehicleNotAvailableException(String vehicleId) {
        super("Vehicle not available: " + vehicleId);
    }
}