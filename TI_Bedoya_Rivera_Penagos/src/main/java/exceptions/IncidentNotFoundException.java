package exceptions;

/** Thrown when an incident ID does not correspond to any registered incident. */
public class IncidentNotFoundException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public IncidentNotFoundException(String incidentId) {
        super("No se encontró ningún incidente con el ID: " + incidentId);
    }
}