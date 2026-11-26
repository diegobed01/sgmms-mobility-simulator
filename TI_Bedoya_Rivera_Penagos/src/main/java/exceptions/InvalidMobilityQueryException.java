package exceptions;

public class InvalidMobilityQueryException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidMobilityQueryException(String message) {
        super(message);
    }
}