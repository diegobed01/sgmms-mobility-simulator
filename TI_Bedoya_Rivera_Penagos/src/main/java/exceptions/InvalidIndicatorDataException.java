package exceptions;

public class InvalidIndicatorDataException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidIndicatorDataException(String message) {
        super(message);
    }
}