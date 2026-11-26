package exceptions;

public class InvalidVehicleException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidVehicleException(String message) {
        super(message);
    }
}
