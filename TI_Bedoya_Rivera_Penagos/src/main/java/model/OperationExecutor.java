package model;

/**
 * Runs the operations requested by the operator from the screens (assign a vehicle, register an
 * incident, move...) and catches any exception, so a failure never closes the application (RF-19).
 * <ul>
 *   <li>If the operation works, the result is a success with "&lt;operation&gt; completada.".</li>
 *   <li>If it throws, the result is a failure with the message chosen by {@link ErrorHandler}: the clear
 *   message of a domain error, or the general message for an unexpected one.</li>
 * </ul>
 * The data is not altered by a failed operation because the managers validate everything before
 * changing anything; this class only guarantees that the error is reported and the app keeps running.
 */
public class OperationExecutor {

    private final ErrorHandler errorHandler;

    public OperationExecutor() {
        this(new ErrorHandler());
    }

    /** @param errorHandler decides which message is shown for each error (null uses a new one) */
    public OperationExecutor(ErrorHandler errorHandler) {
        this.errorHandler = errorHandler == null ? new ErrorHandler() : errorHandler;
    }

    /**
     * Runs the operation and never propagates its exceptions.
     * <p>Time: the time of the operation plus O(m) to build the message. Space: O(m).</p>
     *
     * @param operationName name shown in the confirmation message (e.g. "asignar vehículo")
     * @param operation     what to run; null counts as an unexpected error
     * @return success or failure, always with a message for the operator
     */
    public OperationResult execute(String operationName, Operation operation) {
        String name = operationName == null || operationName.trim().isEmpty() ? "Operación" : operationName.trim();
        if (operation == null) {
            return OperationResult.failure(ErrorHandler.GENERAL_ERROR_MESSAGE);
        }
        try {
            operation.run();
            return OperationResult.success(capitalize(name) + " completada.");
        } catch (Exception e) {
            return OperationResult.failure(messageFor(e));
        }
    }

    /** Asks the ErrorHandler for the message; if even that fails, the general message is used. */
    private String messageFor(Exception e) {
        try {
            String message = errorHandler.getUserMessage(e);
            return message == null || message.trim().isEmpty() ? ErrorHandler.GENERAL_ERROR_MESSAGE : message;
        } catch (RuntimeException handlerError) {
            return ErrorHandler.GENERAL_ERROR_MESSAGE;
        }
    }

    private static String capitalize(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
