package exceptions;

public class InvalidActionException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidActionException(String message) {
        super(message);
    }
}