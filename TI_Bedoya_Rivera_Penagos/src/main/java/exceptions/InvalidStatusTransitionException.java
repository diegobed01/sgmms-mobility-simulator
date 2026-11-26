package exceptions;

public class InvalidStatusTransitionException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
