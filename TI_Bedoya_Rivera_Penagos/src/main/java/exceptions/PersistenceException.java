package exceptions;

public class PersistenceException extends SGMMSException  {
    private static final long serialVersionUID = 1L;

    public PersistenceException(String message) {
        super(message);
    }
}