package exceptions;

/** Thrown when there is no route (no path, or a null/empty route was given). */
public class RouteNotFoundException extends RuntimeException {
    public RouteNotFoundException(String message) {
        super(message);
    }
}
