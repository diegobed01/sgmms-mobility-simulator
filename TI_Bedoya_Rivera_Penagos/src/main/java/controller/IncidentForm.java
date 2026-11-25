package controller;

import exceptions.InvalidIncidentException;

/**
 * Reads the text fields of the "Incidentes" screen. Every invalid value becomes an
 * {@link InvalidIncidentException} with a message the operator can understand, instead of a
 * NumberFormatException that would close the window. It does not use JavaFX, so it is tested with JUnit.
 */
public final class IncidentForm {

    private IncidentForm() {
    }

    /**
     * Coordinate typed by the operator.
     * <p>Time: O(k) for k characters. Space: O(1).</p>
     *
     * @param name "x" or "y", used in the message
     * @throws InvalidIncidentException if the text is empty, not an integer or negative
     */
    public static int coordinate(String text, String name) throws InvalidIncidentException {
        String value = clean(text);
        if (value == null) {
            throw new InvalidIncidentException("Escribe la coordenada " + name + " del incidente.");
        }
        int number;
        try {
            number = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new InvalidIncidentException("La coordenada " + name + " debe ser un número entero, pero es \""
                    + value + "\".");
        }
        if (number < 0) {
            throw new InvalidIncidentException("La coordenada " + name + " no puede ser negativa.");
        }
        return number;
    }

    /**
     * Resolution time in seconds; an empty field means "not given".
     * <p>Time: O(k). Space: O(1).</p>
     *
     * @return the seconds, or null if the field is empty
     * @throws InvalidIncidentException if the text is not a whole number or is negative
     */
    public static Integer resolutionTime(String text) throws InvalidIncidentException {
        String value = clean(text);
        if (value == null) {
            return null;
        }
        try {
            int seconds = Integer.parseInt(value);
            if (seconds < 0) {
                throw new InvalidIncidentException("El tiempo de resolución no puede ser negativo.");
            }
            return seconds;
        } catch (NumberFormatException e) {
            throw new InvalidIncidentException("El tiempo de resolución debe ser un número entero de segundos, pero es \""
                    + value + "\".");
        }
    }

    /** @return the ID without spaces in upper case, or null if the field is empty. Time O(k). */
    public static String optionalId(String text) {
        String value = clean(text);
        return value == null ? null : value.toUpperCase();
    }

    /**
     * ID that must be present (search box).
     *
     * @throws InvalidIncidentException if the field is empty
     */
    public static String requiredId(String text, String what) throws InvalidIncidentException {
        String value = optionalId(text);
        if (value == null) {
            throw new InvalidIncidentException("Escribe el ID del " + what + ".");
        }
        return value;
    }

    private static String clean(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return text.trim();
    }
}
