package exceptions;

/** Thrown when the data of an incident is invalid (null fields, empty description, bad location or bad times). */
public class InvalidIncidentException extends RuntimeException {
    public InvalidIncidentException(String message) {
        super(message);
    }
}
