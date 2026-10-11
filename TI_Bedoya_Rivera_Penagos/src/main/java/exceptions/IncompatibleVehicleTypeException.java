package exceptions;

public class IncompatibleVehicleTypeException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public IncompatibleVehicleTypeException(String message) {
        super(message);
    }
}
