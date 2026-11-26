package exceptions;

/** Thrown when an incident cannot receive a vehicle (already resolved, in progress or with a vehicle). */
public class InvalidAssignmentException extends SGMMSException {
    public InvalidAssignmentException(String message) {
        super(message);
    }
}
