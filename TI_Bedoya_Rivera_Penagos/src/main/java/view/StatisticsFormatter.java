package view;

import model.IncidentType;
import model.Severity;

/**
 * Turns the numbers of the statistics into the texts shown on screen (in Spanish). It does not use
 * JavaFX, so it is tested with plain JUnit.
 */
public final class StatisticsFormatter {

    private StatisticsFormatter() {
    }

    /**
     * Formats simulation seconds as minutes and seconds, e.g. 125.4 -> "2 min 05 s", 42 -> "42 s".
     * Decimals are rounded to the nearest second. Time O(1).
     *
     * @throws IllegalArgumentException if the value is negative or not a number
     */
    public static String duration(double seconds) {
        if (Double.isNaN(seconds) || seconds < 0) {
            throw new IllegalArgumentException("La duración no puede ser negativa: " + seconds);
        }
        long total = Math.round(seconds);
        long minutes = total / 60;
        long rest = total % 60;
        if (minutes == 0) {
            return rest + " s";
        }
        return minutes + " min " + (rest < 10 ? "0" : "") + rest + " s";
    }

    /**
     * Formats a fraction between 0 and 1 as a percentage with one decimal, e.g. 0.5 -> "50.0 %". Time O(1).
     *
     * @throws IllegalArgumentException if the fraction is outside [0, 1]
     */
    public static String percent(double fraction) {
        if (Double.isNaN(fraction) || fraction < 0 || fraction > 1) {
            throw new IllegalArgumentException("La proporción debe estar entre 0 y 1: " + fraction);
        }
        return String.format(java.util.Locale.ROOT, "%.1f %%", fraction * 100);
    }

    /** @return the name of the type as shown to the operator. Time O(1). */
    public static String label(IncidentType type) {
        switch (type) {
            case ACCIDENT:
                return "Accidentes";
            case ROBBERY:
                return "Robos";
            default:
                return "Incendios";
        }
    }

    /** @return the name of the severity as shown to the operator. Time O(1). */
    public static String label(Severity severity) {
        switch (severity) {
            case HIGH:
                return "Alta";
            case MEDIUM:
                return "Media";
            default:
                return "Baja";
        }
    }
}
