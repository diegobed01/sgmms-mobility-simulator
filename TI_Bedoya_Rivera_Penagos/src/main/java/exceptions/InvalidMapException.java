package exceptions;

public class InvalidMapException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidMapException(String message) {
        super(message);
    }
}