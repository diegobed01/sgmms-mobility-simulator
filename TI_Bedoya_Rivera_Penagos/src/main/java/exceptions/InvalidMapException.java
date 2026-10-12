package exceptions;

/** Thrown when a map (matrix, cell code or connectivity) is invalid. */
public class InvalidMapException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidMapException(String message) {
        super(message);
    }
}

