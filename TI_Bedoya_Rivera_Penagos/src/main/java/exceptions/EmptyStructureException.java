package exceptions;

public class EmptyStructureException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public EmptyStructureException(String message) {
        super(message);
    }
}
