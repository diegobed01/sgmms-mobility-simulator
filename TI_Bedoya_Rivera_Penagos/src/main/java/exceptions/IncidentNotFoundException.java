package exceptions;

public class IncidentNotFoundException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public IncidentNotFoundException(String incidentId) {
        super("Incident not found: " + incidentId);
    }
}