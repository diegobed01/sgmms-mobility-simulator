package view;

import model.Incident;
import model.Indicators;

/**
 * Texts of the Monitoring Center: the indicator bar, which is shown on top of every scenario (RF-13), and
 * the lines of the list of incidents by priority. It does not use JavaFX, so it is tested with plain JUnit.
 */
public final class MonitoringFormatter {

    /** Names of the indicators, in the order the bar shows them. */
    public static final String[] NAMES = {
            "Incidentes activos", "Accidentes", "Robos", "Incendios", "Vehículos disponibles", "Puntaje"
    };

    /**
     * Names of the indicators computed on the city graph, shown after {@link #NAMES}: coverage of the
     * Monitoring Center (CyED RF30, BFS), average estimated response time to the active incidents and
     * active incidents that cannot be reached (CyED RF33a, Floyd-Warshall matrix).
     */
    public static final String[] GRAPH_NAMES = {
            "Cobertura del centro", "Tiempo medio de respuesta", "Incidentes sin ruta"
    };

    private static final String NO_DATA = "\u2014";

    private MonitoringFormatter() {
    }

    /**
     * Values of the indicators in the same order as {@link #NAMES}.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @throws IllegalArgumentException if the indicators are null
     */
    public static String[] values(Indicators indicators) {
        if (indicators == null) {
            throw new IllegalArgumentException("No hay indicadores para mostrar.");
        }
        return new String[]{
                String.valueOf(indicators.getTotalIncidents()),
                String.valueOf(indicators.getAccidents()),
                String.valueOf(indicators.getRobberies()),
                String.valueOf(indicators.getFires()),
                String.valueOf(indicators.getAvailableVehicles()),
                String.valueOf(indicators.getScore())
        };
    }

    /**
     * Values of the graph indicators in the same order as {@link #GRAPH_NAMES}, e.g.
     * {"88.9 %", "6.0 s", "0"}. Decimals use a dot and one place.
     * <p>Time: best, average and worst O(1): three fixed conversions. Space: O(1).</p>
     *
     * @throws IllegalArgumentException if the indicators are null
     */
    public static String[] graphValues(Indicators indicators) {
        if (indicators == null) {
            throw new IllegalArgumentException("No hay indicadores para mostrar.");
        }
        return new String[]{
                String.format(java.util.Locale.ROOT, "%.1f %%", indicators.getCoveragePercentage()),
                String.format(java.util.Locale.ROOT, "%.1f s", indicators.getAverageResponseTime()),
                String.valueOf(indicators.getUnreachableIncidents())
        };
    }

    /**
     * Values shown while there is no shared simulation (and therefore no city graph): a dash per indicator.
     * <p>Time: best, average and worst O(1). Space: O(1).</p>
     */
    public static String[] emptyGraphValues() {
        String[] values = new String[GRAPH_NAMES.length];
        for (int i = 0; i < values.length; i++) {
            values[i] = NO_DATA;
        }
        return values;
    }

    /**
     * Level of attention of the city: "Normal" (0-4 active incidents), "Alerta" (5-9) or "Crítico" (10+),
     * used to colour the bar.
     *
     * @throws IllegalArgumentException if the indicators are null
     */
    public static String level(Indicators indicators) {
        if (indicators == null) {
            throw new IllegalArgumentException("No hay indicadores para mostrar.");
        }
        int active = indicators.getTotalIncidents();
        if (active >= 10) {
            return "Crítico";
        }
        return active >= 5 ? "Alerta" : "Normal";
    }

    /**
     * One line of the list of incidents by priority, e.g. "INC-4 | Incendio | gravedad Alta | Pendiente | (3,0)".
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @throws IllegalArgumentException if the incident is null
     */
    public static String priorityLine(Incident incident) {
        if (incident == null) {
            throw new IllegalArgumentException("No hay un incidente para mostrar.");
        }
        String type;
        switch (incident.getType()) {
            case ACCIDENT:
                type = "Accidente";
                break;
            case ROBBERY:
                type = "Robo";
                break;
            default:
                type = "Incendio";
        }
        String severity;
        switch (incident.getSeverity()) {
            case HIGH:
                severity = "Alta";
                break;
            case MEDIUM:
                severity = "Media";
                break;
            default:
                severity = "Baja";
        }
        String status;
        switch (incident.getStatus()) {
            case PENDING:
                status = "Pendiente";
                break;
            case IN_PROGRESS:
                status = "En proceso";
                break;
            default:
                status = "Resuelto";
        }
        return incident.getId() + "  |  " + type + "  |  gravedad " + severity + "  |  " + status
                + "  |  " + incident.getLocation();
    }
}
