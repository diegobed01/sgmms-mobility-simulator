package exceptions;

public class InvalidStateTransitionException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidStateTransitionException(String message) {
        super(message);
    }
}