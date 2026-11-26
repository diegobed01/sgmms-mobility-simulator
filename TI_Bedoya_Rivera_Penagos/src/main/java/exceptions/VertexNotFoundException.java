package exceptions;

/**
 * Thrown by a graph when an operation references a vertex that was never added.
 * It belongs to the data-structure layer, so it does not depend on the SGMMS domain.
 */
public class VertexNotFoundException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public VertexNotFoundException(String message) {
        super(message);
    }
}
