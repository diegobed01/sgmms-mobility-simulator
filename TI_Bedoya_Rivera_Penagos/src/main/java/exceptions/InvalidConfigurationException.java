package exceptions;

public class InvalidConfigurationException extends SGMMSException {
    private static final long serialVersionUID = 1L;

    public InvalidConfigurationException(String message) {
        super(message);
    }
}