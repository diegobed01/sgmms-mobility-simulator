package exceptions;

public class IncidentNotFoundException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public IncidentNotFoundException(String incidentId) {
        super("Incident not found: " + incidentId);
    }
}
