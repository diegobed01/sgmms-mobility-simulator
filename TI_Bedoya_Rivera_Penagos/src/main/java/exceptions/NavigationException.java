package exceptions;

/** Thrown when the operator cannot navigate to a scenario (null target or a scenario that fails to load). */
public class NavigationException extends RuntimeException {

    public NavigationException(String message) {
        super(message);
    }

    public NavigationException(String message, Throwable cause) {
        super(message, cause);
    }
}
