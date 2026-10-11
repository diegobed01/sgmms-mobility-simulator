package exceptions;

public class InvalidMovementException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidMovementException(String message) {
        super(message);
    }
}