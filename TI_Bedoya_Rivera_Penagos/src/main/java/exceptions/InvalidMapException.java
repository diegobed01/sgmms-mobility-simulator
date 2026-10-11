package exceptions;

public class InvalidMapException extends SGMMSException  {
    private static final long serialVersionUID = 1L;

    public InvalidMapException(String message) {
        super(message);
    }
}