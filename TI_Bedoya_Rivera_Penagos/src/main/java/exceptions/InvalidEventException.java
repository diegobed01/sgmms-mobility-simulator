package exceptions;

public class InvalidEventException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidEventException(String message) {
        super(message);
    }
}