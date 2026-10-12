package exceptions;

/** Thrown when a movement is not allowed (unknown key, outside the map or onto an obstacle). */
public class InvalidMovementException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidMovementException(String message) {
        super(message);
    }
}
