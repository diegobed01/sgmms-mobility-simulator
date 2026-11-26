package exceptions;

public class InvalidIndicatorDataException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidIndicatorDataException(String message) {
        super(message);
    }
}