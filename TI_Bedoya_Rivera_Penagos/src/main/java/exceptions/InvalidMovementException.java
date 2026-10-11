package exceptions;

public class InvalidMovementException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidMovementException(String message) {
        super(message);
    }
}