package exceptions;

public class RouteNotFoundException extends SGMMSException  {
    private static final long serialVersionUID = 1L;

    public RouteNotFoundException(String message) {
        super(message);
    }
}