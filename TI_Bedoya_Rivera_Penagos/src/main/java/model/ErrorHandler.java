package model;

/**
 * Turns an exception into a message the operator can understand (RF-19), so the screens can show it
 * and keep running instead of closing.
 * <ul>
 *   <li><b>Expected errors</b>: the exceptions of the {@code exceptions} package (invalid data, vehicle not
 *   available, incident not found...). Their message is already written in Spanish for the user and
 *   names the cause (the ID, the position...), so it is shown as it is.</li>
 *   <li><b>Unexpected errors</b>: anything else (NullPointerException, IllegalStateException...) or an
 *   exception without a message. The user sees {@link #GENERAL_ERROR_MESSAGE}; the technical name of the
 *   exception is never shown.</li>
 * </ul>
 * It has no state, so one instance can be shared by every screen and thread.
 */
public class ErrorHandler {

    /** Message shown when the error was not foreseen by the system. */
    public static final String GENERAL_ERROR_MESSAGE = "Ocurrió un error inesperado. Intenta de nuevo.";

    /** Package of the domain exceptions of SGMMS. */
    private static final String DOMAIN_EXCEPTIONS_PACKAGE = "exceptions";

    public ErrorHandler() {
    }

    /**
     * Returns the text to show to the operator for that exception. It never throws and never returns null.
     * <p>Time: O(m) for a message of m characters. Space: O(m).</p>
     *
     * @param exception the error that happened; null is treated as an unexpected error
     * @return the clear message of an expected error, or {@link #GENERAL_ERROR_MESSAGE}
     */
    public String getUserMessage(Exception exception) {
        if (exception == null || !isExpected(exception)) {
            return GENERAL_ERROR_MESSAGE;
        }
        String message = exception.getMessage();
        if (message == null || message.trim().isEmpty() || mentionsTechnicalName(message, exception)) {
            return GENERAL_ERROR_MESSAGE;
        }
        return message.trim();
    }

    /** @return true if the exception is one of the SGMMS domain exceptions. Time O(1). */
    public boolean isExpected(Exception exception) {
        return exception != null && exception.getClass().getPackageName().equals(DOMAIN_EXCEPTIONS_PACKAGE);
    }

    /** A message that leaks the class name (e.g. "VehicleNotFoundException: V-1") is not shown as it is. */
    private static boolean mentionsTechnicalName(String message, Exception exception) {
        return message.contains("Exception") || message.contains(exception.getClass().getSimpleName());
    }
}
