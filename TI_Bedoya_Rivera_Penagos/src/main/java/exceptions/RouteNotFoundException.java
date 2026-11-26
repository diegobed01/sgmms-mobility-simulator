package exceptions;

/** Thrown when there is no route (no path, or a null/empty route was given). */
public class RouteNotFoundException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public RouteNotFoundException(String message) {
        super(message);
    }
}

