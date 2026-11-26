package exceptions;

public class InvalidScoreException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidScoreException(String message) {
        super(message);
    }
}