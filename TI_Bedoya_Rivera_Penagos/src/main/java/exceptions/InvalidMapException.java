package exceptions;

/** Thrown when a map (matrix, cell code or connectivity) is invalid. */
public class InvalidMapException extends RuntimeException {
    public InvalidMapException(String message) {
        super(message);
    }
}
