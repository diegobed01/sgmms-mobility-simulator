package exceptions;

/** Thrown when a position is outside the map or is not a valid vertex. */
public class InvalidPositionException extends RuntimeException {
    public InvalidPositionException(String message) {
        super(message);
    }
}
