package exceptions;

/**
 * Base of every exception of the SGMMS. It is unchecked ({@link RuntimeException}) so the model can
 * declare the specific exceptions in its methods without forcing every caller to catch them, while the
 * screens can still catch {@code SGMMSException} to show any error of the system with a clear message
 * and keep the application running.
 */
public class SGMMSException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public SGMMSException(String message) {
        super(message);
    }

    public SGMMSException(String message, Throwable cause) {
        super(message, cause);
    }
}
