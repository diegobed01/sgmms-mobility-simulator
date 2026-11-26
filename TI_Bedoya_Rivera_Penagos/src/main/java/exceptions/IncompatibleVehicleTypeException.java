package exceptions;

public class IncompatibleVehicleTypeException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public IncompatibleVehicleTypeException(String message) {
        super(message);
    }
}
