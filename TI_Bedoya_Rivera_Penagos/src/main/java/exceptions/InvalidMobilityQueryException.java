package exceptions;

public class InvalidMobilityQueryException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidMobilityQueryException(String message) {
        super(message);
    }
}