package model;

/**
 * Result of an operation run by {@link OperationExecutor} (RF-19): whether it worked and the message
 * to show to the operator. Immutable.
 */
public class OperationResult {

    private final boolean success;
    private final String message;

    private OperationResult(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    /** @return a successful result with a confirmation message. */
    public static OperationResult success(String message) {
        return new OperationResult(true, message);
    }

    /** @return a failed result with the message that explains the error. */
    public static OperationResult failure(String message) {
        return new OperationResult(false, message);
    }

    public boolean isSuccess() {
        return success;
    }

    /** @return the text to show to the operator; never null. */
    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return (success ? "OK: " : "ERROR: ") + message;
    }
}
