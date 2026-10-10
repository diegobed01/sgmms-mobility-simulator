package exceptions;

public class InvalidIncidentException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidIncidentException(String message) {
        super(message);
    }
}
